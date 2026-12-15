package vn.datvexe.common.geo;

/** Tinh toan dia ly co ban, dung chung cho tracking-service (ETA) va ridepool-service (ghep xe). */
public final class Geo {
    public static final double EARTH_RADIUS_KM = 6371.0088;

    private Geo() {}

    /** Khoang cach duong chim bay (km). */
    public static double haversineKm(GeoPoint a, GeoPoint b) {
        double dLat = Math.toRadians(b.lat() - a.lat());
        double dLng = Math.toRadians(b.lng() - a.lng());
        double h = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(a.lat())) * Math.cos(Math.toRadians(b.lat()))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return 2 * EARTH_RADIUS_KM * Math.asin(Math.min(1, Math.sqrt(h)));
    }

    /** Huong di (do, 0 = Bac, theo chieu kim dong ho). */
    public static double bearingDeg(GeoPoint from, GeoPoint to) {
        double lat1 = Math.toRadians(from.lat()), lat2 = Math.toRadians(to.lat());
        double dLng = Math.toRadians(to.lng() - from.lng());
        double y = Math.sin(dLng) * Math.cos(lat2);
        double x = Math.cos(lat1) * Math.sin(lat2) - Math.sin(lat1) * Math.cos(lat2) * Math.cos(dLng);
        return (Math.toDegrees(Math.atan2(y, x)) + 360) % 360;
    }

    /**
     * Cosine giua 2 vector di chuyen (a1->a2) va (b1->b2) tren mat phang chieu cuc bo.
     * ~1 = cung huong, 0 = vuong goc, -1 = nguoc chieu. Dung de loc "cung huong" khi ghep xe.
     */
    public static double directionCosine(GeoPoint a1, GeoPoint a2, GeoPoint b1, GeoPoint b2) {
        double[] u = toLocalVector(a1, a2);
        double[] v = toLocalVector(b1, b2);
        double nu = Math.hypot(u[0], u[1]), nv = Math.hypot(v[0], v[1]);
        if (nu < 1e-9 || nv < 1e-9) return 1.0;
        return (u[0] * v[0] + u[1] * v[1]) / (nu * nv);
    }

    /** Khoang cach (km) tu diem p toi doan thang [a,b] - dung de kiem tra diem don "nam tren duong di". */
    public static double distanceToSegmentKm(GeoPoint p, GeoPoint a, GeoPoint b) {
        double[] ab = toLocalVector(a, b);
        double[] ap = toLocalVector(a, p);
        double len2 = ab[0] * ab[0] + ab[1] * ab[1];
        double t = len2 == 0 ? 0 : Math.max(0, Math.min(1, (ap[0] * ab[0] + ap[1] * ab[1]) / len2));
        double dx = ap[0] - t * ab[0], dy = ap[1] - t * ab[1];
        return Math.hypot(dx, dy);
    }

    /** Chieu equirectangular cuc bo -> vector (km) - du chinh xac trong pham vi vai tram km. */
    private static double[] toLocalVector(GeoPoint from, GeoPoint to) {
        double meanLat = Math.toRadians((from.lat() + to.lat()) / 2);
        double x = Math.toRadians(to.lng() - from.lng()) * Math.cos(meanLat) * EARTH_RADIUS_KM;
        double y = Math.toRadians(to.lat() - from.lat()) * EARTH_RADIUS_KM;
        return new double[]{x, y};
    }
}
