package vn.datvexe.ridepool.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import vn.datvexe.common.event.Events;
import vn.datvexe.common.event.Topics;
import vn.datvexe.common.geo.GeoPoint;
import vn.datvexe.outbox.OutboxWriter;
import vn.datvexe.ridepool.domain.Entities.PoolTrip;
import vn.datvexe.ridepool.domain.Entities.RideRequestEntity;
import vn.datvexe.ridepool.domain.Repositories.RequestRepo;
import vn.datvexe.ridepool.domain.Repositories.TripRepo;
import vn.datvexe.ridepool.domain.Repositories.VehicleRepo;
import vn.datvexe.ridepool.matching.*;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Chay ghep theo lo moi `batch-seconds`. Trong 1 transaction:
 *   0. Khoa dong job_locks bang FOR UPDATE SKIP LOCKED: nhieu instance ridepool -> chi 1 instance ghep moi luc
 *      (instance khac thay rong thi bo qua lo nay; khoa tu nha khi transaction commit/rollback)
 *   1. het han yeu cau qua khung gio; xe toi gio -> DEPARTED (khong nhan them khach)
 *   2. nap yeu cau OPEN + lo trinh PLANNED + xe ranh -> BatchMatcher
 *   3. luu lo trinh moi/doi, cap nhat khach (MATCHED, gio don du kien) + outbox su kien
 * Lo trinh co @Version: neu bi sua dong thoi (vd khach huy) -> rollback ca lo, lan sau chay lai.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MatchingJob {
    private static final String LOCK_NAME = "ridepool-matcher";

    private final TransactionTemplate tx;
    private final JdbcTemplate jdbc;
    private final RequestRepo requests;
    private final TripRepo trips;
    private final VehicleRepo vehicles;
    private final OutboxWriter outbox;
    private final TravelTimeModel tt;
    private final MatchingConfig cfg;
    private final RidePoolProperties props;

    public record RunStats(int open, int matched, int newTrips, int updatedTrips, int unmatched, long millis) {}

    @Scheduled(fixedDelayString = "#{${app.ridepool.batch-seconds:15} * 1000}", initialDelay = 10_000)
    public void scheduled() {
        try {
            RunStats s = runOnce();
            if (s != null && s.open() > 0) log.info("Ghep xe: {}", s);
        } catch (OptimisticLockingFailureException e) {
            log.info("Lo trinh bi sua dong thoi, se ghep lai o lo sau");
        }
    }

    public RunStats runOnce() {
        return tx.execute(st -> {
            boolean locked = !jdbc.queryForList(
                    "SELECT name FROM job_locks WHERE name = ? FOR UPDATE SKIP LOCKED", String.class, LOCK_NAME).isEmpty();
            if (!locked) return null;
            long t0 = System.nanoTime();
            Instant now = Instant.now();
            requests.expire(now);
            trips.markDeparted(now);
            trips.markCompleted(now.minus(Duration.ofHours(3)));

            List<RideRequestEntity> open = requests.findByStatusOrderByLatestPickup("OPEN", PageRequest.of(0, 500));
            if (open.isEmpty()) return new RunStats(0, 0, 0, 0, 0, 0);

            // Nap lo trinh dang nhan khach
            List<PoolTrip> planned = trips.findByStatusAndDepartAtAfter("PLANNED", now);
            Map<Long, PoolTrip> tripById = planned.stream().collect(Collectors.toMap(PoolTrip::getId, Function.identity()));
            Map<Long, List<RideRequestEntity>> riders = requests.findByPoolTripIdIn(tripById.keySet()).stream()
                    .filter(r -> "MATCHED".equals(r.getStatus()))
                    .collect(Collectors.groupingBy(RideRequestEntity::getPoolTripId));
            List<PoolRoute> routes = new ArrayList<>();
            for (PoolTrip t : planned) {
                PoolRoute r = new PoolRoute(t.getId(), t.getVehicleId(), t.getCapacity(), Mapping.origin(t), t.getDepartAt());
                r.restore(riders.getOrDefault(t.getId(), List.of()).stream().map(Mapping::toModel).toList(),
                        Mapping.stopsFromJson(t.getStopsJson()), tt, cfg);
                if (r.schedule() != null) routes.add(r);
            }
            List<Vehicle> free = vehicles.findFree().stream()
                    .map(v -> new Vehicle(v.getId(), new GeoPoint(v.getLat(), v.getLng()), v.getCapacity())).toList();

            BatchMatcher matcher = new BatchMatcher(tt, cfg);
            var res = matcher.match(open.stream().map(Mapping::toModel).toList(), routes, free, now,
                    props.strategy(), this::nextTripId);

            // ---- luu ket qua ----
            Map<Long, RideRequestEntity> openById = open.stream().collect(Collectors.toMap(RideRequestEntity::getId, Function.identity()));
            Set<PoolRoute> touched = new LinkedHashSet<>(res.newRoutes());
            routes.stream().filter(PoolRoute::changed).forEach(touched::add);
            for (PoolRoute r : touched) {
                PoolTrip t = tripById.getOrDefault(r.id(), null);
                if (t == null) {
                    t = new PoolTrip();
                    t.setId(r.id());
                    t.setVehicleId(r.vehicleId());
                    t.setCapacity(r.capacity());
                    t.setOriginLat(r.origin().lat());
                    t.setOriginLng(r.origin().lng());
                    t.setDepartAt(r.departAt());
                    t.setStatus("PLANNED");
                }
                t.setStopsJson(Mapping.stopsToJson(r.stops()));
                t.setTotalKm(r.schedule().totalKm());
                t.setTotalMinutes(r.schedule().totalMinutes());
                trips.save(t);
                // gio don du kien cua MOI khach tren xe co the doi khi chen khach moi
                for (RideRequestEntity e : requests.findByPoolTripIdIn(List.of(r.id()))) {
                    e.setPickupEta(r.schedule().arrivalOf(e.getId(), Stop.Type.PICKUP));
                }
                outbox.append(Topics.RIDEPOOL_ROUTE_UPDATED, r.id(), new Events.RidePoolRouteUpdated(Events.newId(), now,
                        r.id(), r.vehicleId(), stopsWithEta(r)));
            }
            for (var a : res.assignments().entrySet()) {
                RideRequestEntity e = openById.get(a.getKey());
                PoolRoute r = a.getValue();
                e.setStatus("MATCHED");
                e.setPoolTripId(r.id());
                e.setPickupEta(r.schedule().arrivalOf(e.getId(), Stop.Type.PICKUP));
                outbox.append(Topics.RIDEPOOL_MATCHED, e.getId(), new Events.RidePoolMatched(Events.newId(), now, e.getId(),
                        e.getUserId(), r.id(), r.vehicleId(), e.getPickupEta(), r.requests().size() - 1));
            }
            return new RunStats(open.size(), res.assignments().size(), res.newRoutes().size(),
                    touched.size() - res.newRoutes().size(), res.unmatched().size(), (System.nanoTime() - t0) / 1_000_000);
        });
    }

    /** Cap id lo trinh (MySQL khong co SEQUENCE): LAST_INSERT_ID(expr) gan gia tri cho phien hien tai -> nguyen tu. */
    private long nextTripId() {
        jdbc.update("UPDATE pool_trip_seq SET v = LAST_INSERT_ID(v + 1)");
        Long id = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        return id == null ? 0 : id;
    }

    static List<Events.PoolStop> stopsWithEta(PoolRoute r) {
        var s = r.schedule();
        List<Events.PoolStop> out = new ArrayList<>();
        for (int i = 0; i < s.stops().size(); i++) {
            Stop st = s.stops().get(i);
            out.add(new Events.PoolStop(st.requestId(), st.type().name(), st.point().lat(), st.point().lng(), s.arrivals()[i]));
        }
        return out;
    }
}
