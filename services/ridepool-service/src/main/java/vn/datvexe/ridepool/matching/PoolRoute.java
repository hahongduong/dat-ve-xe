package vn.datvexe.ridepool.matching;

import vn.datvexe.common.geo.GeoPoint;

import java.time.Instant;
import java.util.*;

/**
 * Lo trinh cua 1 xe ghep: xe xuat phat tu origin luc departAt, di qua day stops theo thu tu.
 * Doi tuong co the sua (mutable) - matcher chen khach vao roi danh dau changed.
 */
public final class PoolRoute {
    private final long id;
    private final String vehicleId;
    private final int capacity;
    private final GeoPoint origin;
    private final Instant departAt;
    private final Map<Long, RideRequest> requests = new LinkedHashMap<>();
    private List<Stop> stops = new ArrayList<>();
    private Schedule schedule;
    private boolean changed;

    public PoolRoute(long id, String vehicleId, int capacity, GeoPoint origin, Instant departAt) {
        this.id = id;
        this.vehicleId = vehicleId;
        this.capacity = capacity;
        this.origin = origin;
        this.departAt = departAt;
    }

    /**
     * Ket qua tinh lich: arrivals[i] = luc toi stop i (da gom thoi gian cho den earliestPickup).
     * totalMinutes tinh tu departAt toi diem cuoi; totalKm la quang duong xe chay.
     */
    public record Schedule(List<Stop> stops, Instant[] arrivals, double totalMinutes, double totalKm,
                           Map<Long, Double> rideMinutes) {
        public Instant arrivalOf(long requestId, Stop.Type type) {
            for (int i = 0; i < stops.size(); i++) {
                if (stops.get(i).requestId() == requestId && stops.get(i).type() == type) return arrivals[i];
            }
            return null;
        }
    }

    /** Tinh lich cho mot thu tu diem dung bat ky; Optional.empty() neu vi pham rang buoc. */
    public Optional<Schedule> evaluate(List<Stop> order, Map<Long, RideRequest> reqs, TravelTimeModel tt, MatchingConfig cfg) {
        Instant[] arr = new Instant[order.size()];
        Map<Long, Instant> pickedAt = new HashMap<>();
        Map<Long, Double> ride = new HashMap<>();
        GeoPoint at = origin;
        Instant t = departAt;
        double km = 0;
        int load = 0;
        for (int i = 0; i < order.size(); i++) {
            Stop s = order.get(i);
            RideRequest r = reqs.get(s.requestId());
            km += tt.km(at, s.point());
            t = t.plusMillis((long) (tt.minutes(at, s.point()) * 60_000));
            at = s.point();
            if (s.type() == Stop.Type.PICKUP) {
                if (t.isAfter(r.latestPickup())) return Optional.empty();     // toi tre qua khung gio
                if (t.isBefore(r.earliestPickup())) t = r.earliestPickup();   // toi som thi cho khach
                load += r.passengers();
                if (load > capacity) return Optional.empty();                 // qua tai
                pickedAt.put(r.id(), t);
            } else {
                Instant p = pickedAt.get(r.id());
                if (p == null) return Optional.empty();                       // tra truoc khi don
                double minutes = (t.toEpochMilli() - p.toEpochMilli()) / 60_000.0;
                if (minutes > cfg.maxRideMinutes(tt.minutes(r.pickup(), r.dropoff()))) return Optional.empty(); // vong qua xa
                ride.put(r.id(), minutes);
                load -= r.passengers();
            }
            arr[i] = t;
        }
        double total = (t.toEpochMilli() - departAt.toEpochMilli()) / 60_000.0;
        return Optional.of(new Schedule(List.copyOf(order), arr, total, km, ride));
    }

    /** Ap dung ket qua chen (da kiem tra hop le). */
    public void apply(RideRequest r, Schedule s) {
        requests.put(r.id(), r);
        stops = new ArrayList<>(s.stops());
        schedule = s;
        changed = true;
    }

    /** Khoi phuc tu DB (khong danh dau changed). */
    public void restore(Collection<RideRequest> rs, List<Stop> order, TravelTimeModel tt, MatchingConfig cfg) {
        rs.forEach(r -> requests.put(r.id(), r));
        stops = new ArrayList<>(order);
        schedule = evaluate(stops, requests, tt, cfg).orElse(null);
    }

    public long id() { return id; }
    public String vehicleId() { return vehicleId; }
    public int capacity() { return capacity; }
    public GeoPoint origin() { return origin; }
    public Instant departAt() { return departAt; }
    public Map<Long, RideRequest> requests() { return Collections.unmodifiableMap(requests); }
    public List<Stop> stops() { return Collections.unmodifiableList(stops); }
    public Schedule schedule() { return schedule; }
    public boolean changed() { return changed; }
    public boolean isEmpty() { return stops.isEmpty(); }
    public double totalMinutes() { return schedule == null ? 0 : schedule.totalMinutes(); }
}
