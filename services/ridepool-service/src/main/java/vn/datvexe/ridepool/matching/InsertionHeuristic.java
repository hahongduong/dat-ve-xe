package vn.datvexe.ridepool.matching;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * INSERTION HEURISTIC - trai tim cua bai toan Dial-a-Ride (NP-hard).
 * Lo trinh co n diem dung. Thu chen PICKUP vao vi tri i va DROPOFF vao vi tri j > i (moi cap i,j),
 * tinh lai lich, loai cac phuong an vi pham rang buoc, chon phuong an lam lo trinh dai them IT NHAT.
 * Do phuc tap O(n^2) phuong an x O(n) tinh lich = O(n^3); xe 4-7 cho -> n <= 14 nen rat nhanh.
 * Khong toi uu toan cuc (khong sap xep lai khach cu) nhung giu on dinh lo trinh khach da biet.
 */
public final class InsertionHeuristic {
    private final TravelTimeModel tt;
    private final MatchingConfig cfg;

    public InsertionHeuristic(TravelTimeModel tt, MatchingConfig cfg) {
        this.tt = tt;
        this.cfg = cfg;
    }

    public record Insertion(PoolRoute route, RideRequest request, int pickupIndex, int dropoffIndex,
                            double addedMinutes, PoolRoute.Schedule schedule) {}

    public Optional<Insertion> best(PoolRoute route, RideRequest r) {
        List<Stop> base = route.stops();
        Map<Long, RideRequest> reqs = new HashMap<>(route.requests());
        reqs.put(r.id(), r);
        double before = route.totalMinutes();
        Insertion best = null;
        for (int i = 0; i <= base.size(); i++) {
            for (int j = i; j <= base.size(); j++) {
                List<Stop> order = new ArrayList<>(base.size() + 2);
                order.addAll(base.subList(0, i));
                order.add(Stop.pickup(r));
                order.addAll(base.subList(i, j));
                order.add(Stop.dropoff(r));
                order.addAll(base.subList(j, base.size()));
                var s = route.evaluate(order, reqs, tt, cfg);
                if (s.isEmpty()) continue;
                double added = s.get().totalMinutes() - before;
                if (!route.isEmpty() && added > cfg.maxAddedMinutes()) continue;
                if (best == null || added < best.addedMinutes()) best = new Insertion(route, r, i, j + 1, added, s.get());
            }
        }
        return Optional.ofNullable(best);
    }
}
