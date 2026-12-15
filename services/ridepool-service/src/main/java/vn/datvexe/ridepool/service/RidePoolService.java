package vn.datvexe.ridepool.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.datvexe.common.event.Events;
import vn.datvexe.common.event.Topics;
import vn.datvexe.common.geo.GeoPoint;
import vn.datvexe.common.web.ApiException;
import vn.datvexe.common.web.CurrentUser;
import vn.datvexe.outbox.OutboxWriter;
import vn.datvexe.ridepool.domain.Entities.PoolTrip;
import vn.datvexe.ridepool.domain.Entities.RideRequestEntity;
import vn.datvexe.ridepool.domain.Repositories.RequestRepo;
import vn.datvexe.ridepool.domain.Repositories.TripRepo;
import vn.datvexe.ridepool.matching.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RidePoolService {
    private final RequestRepo requests;
    private final TripRepo trips;
    private final OutboxWriter outbox;
    private final TravelTimeModel tt;
    private final MatchingConfig cfg;
    private final RidePoolProperties props;

    public record CreateRequest(double pickupLat, double pickupLng, double dropoffLat, double dropoffLng,
                                Instant earliestPickup, Integer passengers) {}

    public record FareQuote(double distanceKm, BigDecimal soloFare, BigDecimal poolFare, BigDecimal platformFee) {}

    public record RequestView(long id, String status, double pickupLat, double pickupLng, double dropoffLat, double dropoffLng,
                              Instant earliestPickup, Instant latestPickup, int passengers, double distanceKm,
                              BigDecimal fare, Long poolTripId, Instant pickupEta, Instant createdAt) {}

    public record TripView(long id, String vehicleId, String status, Instant departAt, double totalKm, double totalMinutes,
                           int riders, List<Events.PoolStop> stops) {}

    /**
     * Gia xe ghep = (mo cua + don gia x km) x (1 - giam gia ghep), lam tron len 1.000d.
     * Nen tang thu hoa hong platform-commission tren cuoc (phan con lai cho tai xe).
     */
    public FareQuote quote(GeoPoint a, GeoPoint b, int passengers) {
        double km = tt.km(a, b);
        BigDecimal solo = props.baseFare().add(props.farePerKm().multiply(BigDecimal.valueOf(km)))
                .multiply(BigDecimal.valueOf(passengers));
        BigDecimal pool = roundUp(solo.multiply(BigDecimal.ONE.subtract(props.poolDiscount())));
        return new FareQuote(Math.round(km * 10) / 10.0, roundUp(solo), pool,
                pool.multiply(props.platformCommission()).setScale(0, RoundingMode.HALF_UP));
    }

    @Transactional
    public RequestView create(CurrentUser user, CreateRequest r) {
        GeoPoint a = new GeoPoint(r.pickupLat(), r.pickupLng()), b = new GeoPoint(r.dropoffLat(), r.dropoffLng());
        double km = a.distanceKm(b);
        if (km < 1 || km > 60) throw ApiException.badRequest("INVALID_DISTANCE", "Quang duong xe ghep tu 1 den 60 km");
        int pax = r.passengers() == null ? 1 : r.passengers();
        if (pax < 1 || pax > 3) throw ApiException.badRequest("INVALID_PASSENGERS", "Toi da 3 nguoi moi yeu cau");
        Instant earliest = r.earliestPickup() == null ? Instant.now().plus(Duration.ofMinutes(5)) : r.earliestPickup();
        if (earliest.isBefore(Instant.now().minusSeconds(60)) || earliest.isAfter(Instant.now().plus(Duration.ofDays(2)))) {
            throw ApiException.badRequest("INVALID_TIME", "Gio don phai trong vong 2 ngay toi");
        }
        FareQuote q = quote(a, b, pax);
        RideRequestEntity e = new RideRequestEntity();
        e.setUserId(user.id());
        e.setPickupLat(a.lat()); e.setPickupLng(a.lng());
        e.setDropoffLat(b.lat()); e.setDropoffLng(b.lng());
        e.setEarliestPickup(earliest);
        e.setLatestPickup(earliest.plus(Duration.ofMinutes(10)));
        e.setPassengers(pax);
        e.setStatus("OPEN");
        e.setDistanceKm(q.distanceKm());
        e.setFare(q.poolFare());
        e.setPlatformFee(q.platformFee());
        return view(requests.save(e));
    }

    public List<RequestView> mine(CurrentUser user) {
        return requests.findByUserIdOrderByCreatedAtDesc(user.id(), PageRequest.of(0, 30)).stream().map(RidePoolService::view).toList();
    }

    public RequestView get(CurrentUser user, long id) { return view(owned(user, id)); }

    /** Huy: chua ghep -> huy ngay; da ghep va xe chua chay -> rut khach khoi lo trinh, tinh lai lich cho nguoi con lai. */
    @Transactional
    public RequestView cancel(CurrentUser user, long id) {
        RideRequestEntity e = owned(user, id);
        switch (e.getStatus()) {
            case "OPEN" -> e.setStatus("CANCELLED");
            case "MATCHED" -> {
                PoolTrip t = trips.findById(e.getPoolTripId()).orElseThrow();
                if (!"PLANNED".equals(t.getStatus())) throw ApiException.conflict("ALREADY_DEPARTED", "Xe da xuat phat");
                List<Stop> remaining = Mapping.stopsFromJson(t.getStopsJson()).stream().filter(s -> s.requestId() != id).toList();
                e.setStatus("CANCELLED");
                if (remaining.isEmpty()) {
                    t.setStatus("CANCELLED"); // tra xe ve trang thai ranh
                    t.setStopsJson("[]");
                } else {
                    var others = requests.findByPoolTripIdIn(List.of(t.getId())).stream()
                            .filter(r -> r.getId() != id && "MATCHED".equals(r.getStatus())).toList();
                    PoolRoute route = new PoolRoute(t.getId(), t.getVehicleId(), t.getCapacity(), Mapping.origin(t), t.getDepartAt());
                    route.restore(others.stream().map(Mapping::toModel).toList(), remaining, tt, cfg);
                    t.setStopsJson(Mapping.stopsToJson(remaining));
                    if (route.schedule() != null) {
                        t.setTotalKm(route.schedule().totalKm());
                        t.setTotalMinutes(route.schedule().totalMinutes());
                        others.forEach(o -> o.setPickupEta(route.schedule().arrivalOf(o.getId(), Stop.Type.PICKUP)));
                        outbox.append(Topics.RIDEPOOL_ROUTE_UPDATED, t.getId(), new Events.RidePoolRouteUpdated(Events.newId(),
                                Instant.now(), t.getId(), t.getVehicleId(), MatchingJob.stopsWithEta(route)));
                    }
                }
            }
            default -> { return view(e); }
        }
        return view(e);
    }

    public TripView trip(long id) {
        PoolTrip t = trips.findById(id).orElseThrow(() -> ApiException.notFound("Chuyen xe ghep"));
        var riders = requests.findByPoolTripIdIn(List.of(id)).stream().filter(r -> "MATCHED".equals(r.getStatus())).toList();
        PoolRoute route = new PoolRoute(t.getId(), t.getVehicleId(), t.getCapacity(), Mapping.origin(t), t.getDepartAt());
        route.restore(riders.stream().map(Mapping::toModel).toList(), Mapping.stopsFromJson(t.getStopsJson()), tt, cfg);
        List<Events.PoolStop> stops = route.schedule() == null ? List.of() : MatchingJob.stopsWithEta(route);
        return new TripView(t.getId(), t.getVehicleId(), t.getStatus(), t.getDepartAt(), round(t.getTotalKm()),
                round(t.getTotalMinutes()), riders.size(), stops);
    }

    private RideRequestEntity owned(CurrentUser user, long id) {
        return requests.findById(id).filter(r -> r.getUserId() == user.id())
                .orElseThrow(() -> ApiException.notFound("Yeu cau xe ghep"));
    }

    static RequestView view(RideRequestEntity e) {
        return new RequestView(e.getId(), e.getStatus(), e.getPickupLat(), e.getPickupLng(), e.getDropoffLat(), e.getDropoffLng(),
                e.getEarliestPickup(), e.getLatestPickup(), e.getPassengers(), e.getDistanceKm(), e.getFare(),
                e.getPoolTripId(), e.getPickupEta(), e.getCreatedAt());
    }

    private static BigDecimal roundUp(BigDecimal v) {
        return v.divide(BigDecimal.valueOf(1000), 0, RoundingMode.CEILING).multiply(BigDecimal.valueOf(1000));
    }

    private static double round(double v) { return Math.round(v * 10) / 10.0; }
}
