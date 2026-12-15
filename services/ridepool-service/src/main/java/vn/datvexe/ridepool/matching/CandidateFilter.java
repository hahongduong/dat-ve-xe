package vn.datvexe.ridepool.matching;

import vn.datvexe.common.geo.Geo;
import vn.datvexe.common.geo.GeoPoint;

import java.util.ArrayList;
import java.util.List;

/**
 * Loc nhanh "co dang thu chen khong" TRUOC khi chay insertion (dat hon nhieu). Khach duoc xet neu:
 *   (1) CUNG HUONG: cosine(vector don->tra cua khach, vector tong the cua xe) >= minDirectionCosine
 *   (2) GAN: diem don cach mot diem dung bat ky cua xe <= pickupRadiusKm (2-3 km)
 *       HOAC TIEN DUONG: diem don nam trong hanh lang corridorKm quanh duong di cua xe.
 * Diem tra khong loc o day - rang buoc vong toi da trong PoolRoute.evaluate se lo.
 */
public final class CandidateFilter {
    private final MatchingConfig cfg;

    public CandidateFilter(MatchingConfig cfg) { this.cfg = cfg; }

    public boolean worthTrying(PoolRoute route, RideRequest r) {
        if (route.isEmpty()) return true;
        List<GeoPoint> path = path(route);
        GeoPoint start = path.get(1), end = path.get(path.size() - 1); // bo origin (vi tri xe truoc khi don)
        if (Geo.directionCosine(start, end, r.pickup(), r.dropoff()) < cfg.minDirectionCosine()) return false;
        for (int i = 0; i < path.size(); i++) {
            if (Geo.haversineKm(path.get(i), r.pickup()) <= cfg.pickupRadiusKm()) return true;
            if (i > 0 && Geo.distanceToSegmentKm(r.pickup(), path.get(i - 1), path.get(i)) <= cfg.corridorKm()) return true;
        }
        return false;
    }

    /** origin + cac diem dung, dung de lap chi muc va kiem tra hanh lang. */
    public static List<GeoPoint> path(PoolRoute route) {
        List<GeoPoint> p = new ArrayList<>(route.stops().size() + 1);
        p.add(route.origin());
        route.stops().forEach(s -> p.add(s.point()));
        return p;
    }

    /** Diem mau doc duong di moi ~1 km de dua vao GridIndex (hanh lang tien duong). */
    public static List<GeoPoint> samples(PoolRoute route) {
        List<GeoPoint> path = path(route), out = new ArrayList<>();
        for (int i = 1; i < path.size(); i++) {
            GeoPoint a = path.get(i - 1), b = path.get(i);
            int n = Math.max(1, (int) Math.ceil(Geo.haversineKm(a, b)));
            for (int k = 0; k <= n; k++) {
                double t = (double) k / n;
                out.add(new GeoPoint(a.lat() + t * (b.lat() - a.lat()), a.lng() + t * (b.lng() - a.lng())));
            }
        }
        if (out.isEmpty()) out.add(route.origin());
        return out;
    }
}
