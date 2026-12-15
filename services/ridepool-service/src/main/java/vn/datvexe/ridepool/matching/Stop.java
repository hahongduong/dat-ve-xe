package vn.datvexe.ridepool.matching;

import vn.datvexe.common.geo.GeoPoint;

/** Mot diem dung trong lo trinh: don (PICKUP) hoac tra (DROPOFF) cua mot yeu cau. */
public record Stop(long requestId, Type type, GeoPoint point) {
    public enum Type { PICKUP, DROPOFF }

    public static Stop pickup(RideRequest r) { return new Stop(r.id(), Type.PICKUP, r.pickup()); }
    public static Stop dropoff(RideRequest r) { return new Stop(r.id(), Type.DROPOFF, r.dropoff()); }
}
