package vn.datvexe.ridepool.matching;

import vn.datvexe.common.geo.Geo;

import java.time.Instant;
import java.util.*;
import java.util.function.Function;
import java.util.function.LongSupplier;

/**
 * GHEP THEO LO (batch): cu moi X giay gom cac yeu cau moi roi ghep cung luc thay vi ghep ngay tung yeu cau.
 * Trade-off: cho lau hon mot chut, doi lai nhin duoc nhieu khach cung luc -> ghep tot hon.
 *
 *   Pha A - chen vao xe da co lo trinh (chua xuat phat):
 *       GREEDY    : lap: chon cap (khach, xe) them it phut nhat toan cuc, ap dung, tinh lai cho xe vua doi.
 *       HUNGARIAN : moi vong giai bai toan phan cong toi uu (moi xe nhan <= 1 khach / vong), lap den khi het.
 *   Pha B - khach con lai: thu chen vao xe vua mo trong lo nay, khong duoc thi lay xe ranh GAN NHAT mo lo trinh moi.
 */
public final class BatchMatcher {
    public enum Strategy { GREEDY, HUNGARIAN }

    /** Hungarian O(n^3): ma tran qua lon thi lui ve greedy de giu thoi gian phan hoi. */
    static final int HUNGARIAN_MAX = 400;

    private final TravelTimeModel tt;
    private final MatchingConfig cfg;
    private final InsertionHeuristic insertion;
    private final CandidateFilter filter;

    public BatchMatcher(TravelTimeModel tt, MatchingConfig cfg) {
        this.tt = tt;
        this.cfg = cfg;
        this.insertion = new InsertionHeuristic(tt, cfg);
        this.filter = new CandidateFilter(cfg);
    }

    public record Result(Map<Long, PoolRoute> assignments, List<PoolRoute> newRoutes, List<RideRequest> unmatched,
                         int candidatePairsEvaluated) {}

    /**
     * @param requests    yeu cau dang cho ghep
     * @param openRoutes  lo trinh da co, chua xuat phat (co the chen them)
     * @param freeVehicles xe ranh; null = doi xe vo han (mo phong: xe xuat hien ngay tai diem don)
     * @param newRouteId  sinh id cho lo trinh moi
     */
    public Result match(List<RideRequest> requests, List<PoolRoute> openRoutes, List<Vehicle> freeVehicles,
                        Instant now, Strategy strategy, LongSupplier newRouteId) {
        Map<Long, PoolRoute> assigned = new LinkedHashMap<>();
        int[] evaluated = {0};
        List<RideRequest> pending = new ArrayList<>(requests);
        pending.sort(Comparator.comparing(RideRequest::latestPickup));

        // ---- Pha A: chen vao lo trinh san co ----
        List<PoolRoute> routes = new ArrayList<>(openRoutes);
        boolean useHungarian = strategy == Strategy.HUNGARIAN && pending.size() <= HUNGARIAN_MAX && routes.size() <= HUNGARIAN_MAX;
        if (useHungarian) hungarianRounds(pending, routes, assigned, evaluated);
        else greedy(pending, routes, assigned, evaluated);

        // ---- Pha B: mo lo trinh moi cho khach con lai ----
        List<PoolRoute> created = new ArrayList<>();
        List<Vehicle> vehicles = freeVehicles == null ? null : new ArrayList<>(freeVehicles);
        List<RideRequest> unmatched = new ArrayList<>();
        for (RideRequest r : pending) {
            if (assigned.containsKey(r.id())) continue;
            InsertionHeuristic.Insertion best = null;
            for (PoolRoute route : created) {
                if (!filter.worthTrying(route, r)) continue;
                evaluated[0]++;
                var ins = insertion.best(route, r);
                if (ins.isPresent() && (best == null || ins.get().addedMinutes() < best.addedMinutes())) best = ins.get();
            }
            if (best != null) {
                best.route().apply(r, best.schedule());
                assigned.put(r.id(), best.route());
                continue;
            }
            var opened = openRoute(r, vehicles, now, newRouteId);
            if (opened == null) { unmatched.add(r); continue; } // het xe ranh, hoac khong xe nao kip khung gio
            PoolRoute fresh = opened.route();
            fresh.apply(r, opened.insertion().schedule());
            if (vehicles != null) vehicles.removeIf(v -> v.id().equals(fresh.vehicleId())); // chi lay xe khi mo lo trinh thanh cong
            created.add(fresh);
            assigned.put(r.id(), fresh);
        }
        return new Result(assigned, created, unmatched, evaluated[0]);
    }

    private void greedy(List<RideRequest> pending, List<PoolRoute> routes, Map<Long, PoolRoute> assigned, int[] evaluated) {
        GridIndex<PoolRoute> grid = index(routes);
        double reach = Math.max(cfg.pickupRadiusKm(), cfg.corridorKm());
        // Hang doi uu tien theo so phut them; muc cu (xe da doi sau khi tinh) bi bo qua nho version.
        Map<PoolRoute, Integer> version = new HashMap<>();
        PriorityQueue<Object[]> pq = new PriorityQueue<>(Comparator.comparingDouble(o -> ((InsertionHeuristic.Insertion) o[0]).addedMinutes()));
        Function<RideRequest, Set<PoolRoute>> candidates = r -> grid.near(r.pickup(), reach);
        for (RideRequest r : pending) {
            for (PoolRoute route : candidates.apply(r)) push(pq, route, r, version, evaluated);
        }
        while (!pq.isEmpty()) {
            Object[] top = pq.poll();
            var ins = (InsertionHeuristic.Insertion) top[0];
            if (assigned.containsKey(ins.request().id())) continue;
            if ((int) top[1] != version.getOrDefault(ins.route(), 0)) continue; // xe da thay doi -> muc nay het han
            ins.route().apply(ins.request(), ins.schedule());
            assigned.put(ins.request().id(), ins.route());
            version.merge(ins.route(), 1, Integer::sum);
            CandidateFilter.samples(ins.route()).forEach(p -> grid.add(p, ins.route()));
            for (RideRequest r : pending) {     // tinh lai cho xe vua doi (khach chua ghep o gan xe do)
                if (!assigned.containsKey(r.id()) && candidates.apply(r).contains(ins.route())) {
                    push(pq, ins.route(), r, version, evaluated);
                }
            }
        }
    }

    private void push(PriorityQueue<Object[]> pq, PoolRoute route, RideRequest r, Map<PoolRoute, Integer> version, int[] evaluated) {
        if (!filter.worthTrying(route, r)) return;
        evaluated[0]++;
        insertion.best(route, r).ifPresent(ins -> pq.add(new Object[]{ins, version.getOrDefault(route, 0)}));
    }

    private void hungarianRounds(List<RideRequest> pending, List<PoolRoute> routes, Map<Long, PoolRoute> assigned, int[] evaluated) {
        double reach = Math.max(cfg.pickupRadiusKm(), cfg.corridorKm());
        while (true) {
            GridIndex<PoolRoute> grid = index(routes);
            List<RideRequest> left = pending.stream().filter(r -> !assigned.containsKey(r.id())).toList();
            if (left.isEmpty() || routes.isEmpty()) return;
            double[][] cost = new double[left.size()][routes.size()];
            InsertionHeuristic.Insertion[][] options = new InsertionHeuristic.Insertion[left.size()][routes.size()];
            Map<PoolRoute, Integer> col = new HashMap<>();
            for (int j = 0; j < routes.size(); j++) col.put(routes.get(j), j);
            boolean any = false;
            for (int i = 0; i < left.size(); i++) {
                Arrays.fill(cost[i], Hungarian.INF);
                for (PoolRoute route : grid.near(left.get(i).pickup(), reach)) {
                    if (!filter.worthTrying(route, left.get(i))) continue;
                    evaluated[0]++;
                    var ins = insertion.best(route, left.get(i));
                    if (ins.isPresent()) {
                        int j = col.get(route);
                        cost[i][j] = ins.get().addedMinutes();
                        options[i][j] = ins.get();
                        any = true;
                    }
                }
            }
            if (!any) return;
            int[] a = Hungarian.solve(cost);
            boolean progress = false;
            for (int i = 0; i < a.length; i++) {
                if (a[i] < 0 || options[i][a[i]] == null) continue;
                var ins = options[i][a[i]];
                ins.route().apply(ins.request(), ins.schedule());
                assigned.put(ins.request().id(), ins.route());
                progress = true;
            }
            if (!progress) return;
        }
    }

    private GridIndex<PoolRoute> index(List<PoolRoute> routes) {
        GridIndex<PoolRoute> grid = GridIndex.oneKm();
        for (PoolRoute r : routes) CandidateFilter.samples(r).forEach(p -> grid.add(p, r));
        return grid;
    }

    private record Opened(PoolRoute route, InsertionHeuristic.Insertion insertion) {}

    /**
     * Mo lo trinh moi: xet toi da 5 xe ranh GAN NHAT, lay xe dau tien KIP khung gio don
     * (xe gan nhat co the van khong kip neu dang o xa ma khach can di ngay).
     */
    private Opened openRoute(RideRequest r, List<Vehicle> vehicles, Instant now, LongSupplier newRouteId) {
        if (vehicles == null) { // mo phong: xe xuat hien tai diem don, xuat phat dung gio som nhat
            Instant depart = r.earliestPickup().isAfter(now) ? r.earliestPickup() : now;
            PoolRoute route = new PoolRoute(newRouteId.getAsLong(), "SIM-" + r.id(), cfg.vehicleCapacity(), r.pickup(), depart);
            return insertion.best(route, r).map(i -> new Opened(route, i)).orElse(null);
        }
        List<Vehicle> nearest = vehicles.stream().filter(v -> v.capacity() >= r.passengers())
                .sorted(Comparator.comparingDouble(v -> Geo.haversineKm(v.location(), r.pickup()))).limit(5).toList();
        for (Vehicle v : nearest) {
            // Xe roi vi tri hien tai sao cho toi diem don vua luc khach san sang (khong som hon hien tai)
            Instant depart = r.earliestPickup().minusMillis((long) (tt.minutes(v.location(), r.pickup()) * 60_000));
            if (depart.isBefore(now)) depart = now;
            PoolRoute route = new PoolRoute(newRouteId.getAsLong(), v.id(), v.capacity(), v.location(), depart);
            var ins = insertion.best(route, r);
            if (ins.isPresent()) return new Opened(route, ins.get());
        }
        return null;
    }
}
