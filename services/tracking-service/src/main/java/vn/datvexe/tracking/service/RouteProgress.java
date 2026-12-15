package vn.datvexe.tracking.service;

import vn.datvexe.common.geo.Geo;
import vn.datvexe.common.geo.GeoPoint;
import vn.datvexe.tracking.client.TripClient.StopView;

import java.util.List;

/**
 * Chieu vi tri GPS len lo trinh (day diem dung) -> xe da di duoc bao nhieu km duong bo.
 * Cach lam: tim doan [stop i, stop i+1] gan diem GPS nhat, tinh ti le t tren doan do,
 * km da di = km(stop i) + t * (km(stop i+1) - km(stop i)).
 * Dung km duong bo cua tuyen (route_stops.km_from_start) thay vi duong chim bay -> ETA sat thuc te hon.
 */
public final class RouteProgress {
    private RouteProgress() {}

    public record Progress(int segmentIndex, double kmTraveled, double offRouteKm) {}

    public static Progress locate(List<StopView> stops, GeoPoint p) {
        int best = 0;
        double bestDist = Double.MAX_VALUE;
        for (int i = 0; i < stops.size() - 1; i++) {
            double d = Geo.distanceToSegmentKm(p, pt(stops.get(i)), pt(stops.get(i + 1)));
            if (d < bestDist) { bestDist = d; best = i; }
        }
        StopView a = stops.get(best), b = stops.get(best + 1);
        double segStraight = Geo.haversineKm(pt(a), pt(b));
        double fromA = Geo.haversineKm(pt(a), p);
        double t = segStraight < 1e-6 ? 0 : Math.max(0, Math.min(1, fromA / segStraight));
        double km = a.kmFromStart() + t * (b.kmFromStart() - a.kmFromStart());
        return new Progress(best, km, bestDist);
    }

    static GeoPoint pt(StopView s) { return new GeoPoint(s.lat(), s.lng()); }
}
