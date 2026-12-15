package vn.datvexe.tracking.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.time.Instant;
import java.util.List;

@FeignClient(name = "trip-service")
public interface TripClient {
    record StopView(int order, long stopId, String name, String province, double lat, double lng,
                    double kmFromStart, Instant eta) {}

    record TripDetail(long tripId, long routeId, String routeName, long operatorId, String busPlate, String busType,
                      int seatCount, Instant departureTime, String status, List<StopView> stops) {}

    @GetMapping("/api/trips/{id}")
    TripDetail trip(@PathVariable("id") long id);
}
