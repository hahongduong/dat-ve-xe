package vn.datvexe.ridepool.matching;

import vn.datvexe.common.geo.GeoPoint;

/** Xe ranh (chua co lo trinh) - ung vien mo lo trinh moi. */
public record Vehicle(String id, GeoPoint location, int capacity) {}
