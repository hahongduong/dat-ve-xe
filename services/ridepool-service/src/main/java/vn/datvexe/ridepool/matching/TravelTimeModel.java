package vn.datvexe.ridepool.matching;

import vn.datvexe.common.geo.GeoPoint;

/**
 * Thoi gian di chuyen giua 2 diem (phut). Tach interface de thay the:
 *  - HaversineTravelTime: uoc luong nhanh, khong can dich vu ngoai (mac dinh, dung cho test/mo phong)
 *  - Co the cai them OSRM (OpenStreetMap tu host) cho duong bo that ma khong doi thuat toan.
 */
public interface TravelTimeModel {
    double minutes(GeoPoint a, GeoPoint b);

    double km(GeoPoint a, GeoPoint b);
}
