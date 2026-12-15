package vn.datvexe.ridepool.matching;

import vn.datvexe.common.geo.Geo;
import vn.datvexe.common.geo.GeoPoint;

/**
 * Uoc luong: km duong bo = km chim bay x roadFactor (do vong ~1.3 o do thi VN), toc do trung binh co dinh.
 */
public record HaversineTravelTime(double speedKmh, double roadFactor) implements TravelTimeModel {
    public static HaversineTravelTime urban() { return new HaversineTravelTime(25, 1.3); }

    @Override
    public double km(GeoPoint a, GeoPoint b) { return Geo.haversineKm(a, b) * roadFactor; }

    @Override
    public double minutes(GeoPoint a, GeoPoint b) { return km(a, b) / speedKmh * 60; }
}
