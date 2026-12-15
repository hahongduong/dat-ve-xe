package vn.datvexe.ridepool.service;

import com.fasterxml.jackson.core.type.TypeReference;
import vn.datvexe.common.event.EventJson;
import vn.datvexe.common.geo.GeoPoint;
import vn.datvexe.ridepool.domain.Entities.PoolTrip;
import vn.datvexe.ridepool.domain.Entities.RideRequestEntity;
import vn.datvexe.ridepool.matching.RideRequest;
import vn.datvexe.ridepool.matching.Stop;

import java.util.List;

/** Chuyen doi giua entity (DB) va mo hinh thuat toan (thuan Java, khong phu thuoc Spring). */
final class Mapping {
    private Mapping() {}

    record StopJson(long requestId, String type, double lat, double lng) {}

    static RideRequest toModel(RideRequestEntity e) {
        return new RideRequest(e.getId(), e.getUserId(), new GeoPoint(e.getPickupLat(), e.getPickupLng()),
                new GeoPoint(e.getDropoffLat(), e.getDropoffLng()), e.getEarliestPickup(), e.getLatestPickup(), e.getPassengers());
    }

    static String stopsToJson(List<Stop> stops) {
        return EventJson.write(stops.stream().map(s -> new StopJson(s.requestId(), s.type().name(), s.point().lat(), s.point().lng())).toList());
    }

    static List<Stop> stopsFromJson(String json) {
        try {
            List<StopJson> l = EventJson.mapper().readValue(json, new TypeReference<>() {});
            return l.stream().map(s -> new Stop(s.requestId(), Stop.Type.valueOf(s.type()), new GeoPoint(s.lat(), s.lng()))).toList();
        } catch (Exception e) {
            throw new IllegalStateException("stops_json hong", e);
        }
    }

    static GeoPoint origin(PoolTrip t) { return new GeoPoint(t.getOriginLat(), t.getOriginLng()); }
}
