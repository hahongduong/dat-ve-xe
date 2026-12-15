package vn.datvexe.common.geo;

/** Toa do WGS84. */
public record GeoPoint(double lat, double lng) {
    public double distanceKm(GeoPoint other) { return Geo.haversineKm(this, other); }
}
