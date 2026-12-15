package vn.datvexe.ridepool.matching;

import vn.datvexe.common.geo.GeoPoint;

import java.time.Instant;

/**
 * Yeu cau di xe ghep: don o pickup trong khung gio [earliestPickup, latestPickup], tra o dropoff.
 * passengers: so nguoi di cung (chiem bay nhieu cho).
 */
public record RideRequest(long id, long userId, GeoPoint pickup, GeoPoint dropoff,
                          Instant earliestPickup, Instant latestPickup, int passengers) {
    public RideRequest {
        if (passengers < 1) throw new IllegalArgumentException("passengers >= 1");
        if (latestPickup.isBefore(earliestPickup)) throw new IllegalArgumentException("Khung gio don khong hop le");
    }
}
