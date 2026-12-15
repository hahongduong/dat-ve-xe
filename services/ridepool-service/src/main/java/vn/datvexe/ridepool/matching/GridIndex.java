package vn.datvexe.ridepool.matching;

import vn.datvexe.common.geo.GeoPoint;

import java.util.*;

/**
 * Chi muc khong gian dang luoi (~1.1 km moi o). Thay vi so 1 khach voi MOI xe (O(N x R)),
 * chi xet xe co diem nam trong cac o lan can -> loc tu hang nghin xuong vai chuc ung vien.
 * (Cung y tuong voi geohash / Uber H3, tu cai dat de khong phu thuoc thu vien native.)
 */
public final class GridIndex<T> {
    private final double cellDeg;
    private final Map<Long, Set<T>> cells = new HashMap<>();

    public GridIndex(double cellDeg) { this.cellDeg = cellDeg; }

    public static <T> GridIndex<T> oneKm() { return new GridIndex<>(0.01); }

    public void add(GeoPoint p, T value) {
        cells.computeIfAbsent(key(cellOf(p.lat()), cellOf(p.lng())), k -> new HashSet<>()).add(value);
    }

    /** Moi gia tri co diem trong pham vi ~radiusKm (theo o luoi, co the du mot chut - loc chinh xac o buoc sau). */
    public Set<T> near(GeoPoint p, double radiusKm) {
        int dLat = (int) Math.ceil(radiusKm / 111.0 / cellDeg);
        int dLng = (int) Math.ceil(radiusKm / (111.0 * Math.max(0.1, Math.cos(Math.toRadians(p.lat())))) / cellDeg);
        long cy = cellOf(p.lat()), cx = cellOf(p.lng());
        Set<T> out = new HashSet<>();
        for (long y = cy - dLat; y <= cy + dLat; y++) {
            for (long x = cx - dLng; x <= cx + dLng; x++) {
                Set<T> s = cells.get(key(y, x));
                if (s != null) out.addAll(s);
            }
        }
        return out;
    }

    private long cellOf(double deg) { return (long) Math.floor(deg / cellDeg); }

    private static long key(long y, long x) { return (y << 32) ^ (x & 0xffffffffL); }
}
