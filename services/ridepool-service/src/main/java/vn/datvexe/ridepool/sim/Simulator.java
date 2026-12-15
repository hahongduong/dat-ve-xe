package vn.datvexe.ridepool.sim;

import vn.datvexe.common.geo.Geo;
import vn.datvexe.common.geo.GeoPoint;
import vn.datvexe.ridepool.matching.*;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

/**
 * MO PHONG ghep xe tai TP.HCM de DO hieu qua thuat toan (con so dua vao CV phai tu do, khong bia).
 *
 * Kich ban: N khach dat xe ghep trong `windowMinutes` phut; diem don/tra phan bo quanh cac diem nong
 * (Q1, Tan Son Nhat, Thu Duc, Q7, Go Vap, Binh Thanh, Cho Lon) lech chuan ~1.5 km. Khach dat truoc 15 phut,
 * khung gio don 10 phut. Doi xe khong gioi han (do so xe CAN dung). Moi `batchSeconds` chay matcher 1 lan;
 * xe chi nhan them khach khi chua xuat phat.
 *
 * So sanh voi khong ghep (moi khach 1 xe chay thang): so xe, tong km xe chay, % khach phai di vong.
 */
public final class Simulator {

    public record Params(int requests, int windowMinutes, int batchSeconds, BatchMatcher.Strategy strategy, long seed) {
        public Params {
            if (requests < 1 || requests > 5000) throw new IllegalArgumentException("requests trong khoang 1..5000");
            if (windowMinutes < 5 || windowMinutes > 240) throw new IllegalArgumentException("windowMinutes 5..240");
            if (batchSeconds < 0 || batchSeconds > 600) throw new IllegalArgumentException("batchSeconds 0..600");
        }
    }

    public record Metrics(int requests, int vehiclesUsed, int vehiclesWithoutPooling, double vehiclesSavedPct,
                          int sharedRequests, double sharedPct, double avgRequestsPerVehicle,
                          double vehicleKmPooled, double vehicleKmSolo, double kmSavedPct,
                          double avgDetourPct, double p95DetourPct, double avgAddedMinutes,
                          int unmatched, long candidatePairs, long computeMillis) {}

    public record RouteView(long id, int riders, double km, List<double[]> path) {}

    public record Result(Params params, Metrics metrics, List<RouteView> routes) {}

    static final GeoPoint[] HOTSPOTS = {
            new GeoPoint(10.7769, 106.7009), // Q1 - Ben Thanh
            new GeoPoint(10.8185, 106.6588), // San bay Tan Son Nhat
            new GeoPoint(10.8700, 106.8030), // Thu Duc - Lang Dai hoc
            new GeoPoint(10.7290, 106.7190), // Q7 - Phu My Hung
            new GeoPoint(10.8386, 106.6655), // Go Vap
            new GeoPoint(10.8106, 106.7091), // Binh Thanh
            new GeoPoint(10.7540, 106.6630), // Cho Lon - Q5
    };
    static final double[] WEIGHTS = {0.24, 0.16, 0.14, 0.14, 0.12, 0.12, 0.08};

    private final TravelTimeModel tt;
    private final MatchingConfig cfg;

    public Simulator(TravelTimeModel tt, MatchingConfig cfg) { this.tt = tt; this.cfg = cfg; }

    public Result run(Params p) {
        Random rnd = new Random(p.seed());
        Instant t0 = Instant.parse("2027-01-04T07:00:00Z");
        List<RideRequest> all = generate(p, rnd, t0);
        // thoi diem dat = 15 phut truoc gio don som nhat
        all.sort(Comparator.comparing(RideRequest::earliestPickup));

        BatchMatcher matcher = new BatchMatcher(tt, cfg);
        AtomicLong ids = new AtomicLong(1);
        List<PoolRoute> routes = new ArrayList<>();
        Map<Long, PoolRoute> assigned = new HashMap<>();
        int unmatched = 0;
        long pairs = 0;
        long start = System.nanoTime();

        int i = 0;
        while (i < all.size()) {
            Instant now = all.get(i).earliestPickup().minus(Duration.ofMinutes(15));
            Instant batchEnd = now.plusSeconds(p.batchSeconds());
            List<RideRequest> batch = new ArrayList<>();
            while (i < all.size() && (batch.isEmpty() || !all.get(i).earliestPickup().minus(Duration.ofMinutes(15)).isAfter(batchEnd))) {
                batch.add(all.get(i++));
            }
            Instant decisionTime = p.batchSeconds() == 0 ? now : batchEnd;
            List<PoolRoute> open = routes.stream().filter(r -> r.departAt().isAfter(decisionTime)).toList();
            var res = matcher.match(batch, open, null, decisionTime, p.strategy(), ids::getAndIncrement);
            routes.addAll(res.newRoutes());
            assigned.putAll(res.assignments());
            unmatched += res.unmatched().size();
            pairs += res.candidatePairsEvaluated();
        }
        long ms = (System.nanoTime() - start) / 1_000_000;
        return new Result(p, metrics(all, routes, unmatched, pairs, ms), views(routes));
    }

    private Metrics metrics(List<RideRequest> all, List<PoolRoute> routes, int unmatched, long pairs, long ms) {
        double soloKm = 0, pooledKm = 0;
        List<Double> detours = new ArrayList<>();
        int shared = 0;
        for (RideRequest r : all) soloKm += tt.km(r.pickup(), r.dropoff());
        for (PoolRoute route : routes) {
            var s = route.schedule();
            // xe xuat phat tai diem don dau tien -> km = quang duong lo trinh
            pooledKm += s.totalKm();
            if (route.requests().size() > 1) shared += route.requests().size();
            for (var e : s.rideMinutes().entrySet()) {
                RideRequest r = route.requests().get(e.getKey());
                double direct = tt.minutes(r.pickup(), r.dropoff());
                detours.add(direct < 1e-6 ? 0 : (e.getValue() / direct - 1) * 100);
            }
        }
        Collections.sort(detours);
        double avgDetour = detours.stream().mapToDouble(d -> d).average().orElse(0);
        double p95 = detours.isEmpty() ? 0 : detours.get((int) Math.min(detours.size() - 1, Math.floor(detours.size() * 0.95)));
        double avgDirect = all.stream().mapToDouble(r -> tt.minutes(r.pickup(), r.dropoff())).average().orElse(0);
        int n = all.size(), v = routes.size();
        return new Metrics(n, v, n, pct(n - v, n), shared, pct(shared, n), round(n / (double) Math.max(1, v)),
                round(pooledKm), round(soloKm), pct(soloKm - pooledKm, soloKm), round(avgDetour), round(p95),
                round(avgDirect * avgDetour / 100), unmatched, pairs, ms);
    }

    private List<RouteView> views(List<PoolRoute> routes) {
        return routes.stream().filter(r -> r.requests().size() > 1).limit(300).map(r -> {
            List<double[]> path = new ArrayList<>();
            r.stops().forEach(s -> path.add(new double[]{s.point().lat(), s.point().lng()}));
            return new RouteView(r.id(), r.requests().size(), round(r.schedule().totalKm()), path);
        }).toList();
    }

    static List<RideRequest> generate(Params p, Random rnd, Instant t0) {
        List<RideRequest> out = new ArrayList<>(p.requests());
        for (int k = 0; k < p.requests(); k++) {
            int a = pick(rnd), b;
            do { b = pick(rnd); } while (b == a);
            GeoPoint pickup = jitter(HOTSPOTS[a], rnd), dropoff = jitter(HOTSPOTS[b], rnd);
            if (Geo.haversineKm(pickup, dropoff) < 2) { k--; continue; }
            Instant earliest = t0.plusSeconds((long) (rnd.nextDouble() * p.windowMinutes() * 60));
            out.add(new RideRequest(k + 1, k + 1, pickup, dropoff, earliest, earliest.plus(Duration.ofMinutes(10)),
                    rnd.nextDouble() < 0.8 ? 1 : 2));
        }
        return out;
    }

    private static int pick(Random rnd) {
        double x = rnd.nextDouble(), acc = 0;
        for (int i = 0; i < WEIGHTS.length; i++) { acc += WEIGHTS[i]; if (x < acc) return i; }
        return WEIGHTS.length - 1;
    }

    /** Lech ngau nhien phan phoi chuan ~1.5 km quanh diem nong. */
    private static GeoPoint jitter(GeoPoint c, Random rnd) {
        double km = 1.5;
        return new GeoPoint(c.lat() + rnd.nextGaussian() * km / 111.0,
                c.lng() + rnd.nextGaussian() * km / (111.0 * Math.cos(Math.toRadians(c.lat()))));
    }

    private static double pct(double part, double whole) { return whole == 0 ? 0 : round(part / whole * 100); }
    private static double round(double v) { return Math.round(v * 10) / 10.0; }
}
