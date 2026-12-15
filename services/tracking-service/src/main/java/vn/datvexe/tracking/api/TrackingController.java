package vn.datvexe.tracking.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import vn.datvexe.common.security.Roles;
import vn.datvexe.common.web.CurrentUser;
import vn.datvexe.tracking.service.BusSimulator;
import vn.datvexe.tracking.service.LocationStore;
import vn.datvexe.tracking.service.TrackingService;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/tracking")
@RequiredArgsConstructor
public class TrackingController {
    private final TrackingService tracking;
    private final BusSimulator simulator;

    public record LocationRequest(@NotNull Long tripId, @NotBlank String vehicleId,
                                  @DecimalMin("-90") @DecimalMax("90") double lat,
                                  @DecimalMin("-180") @DecimalMax("180") double lng,
                                  @PositiveOrZero double speedKmh, double heading, Instant recordedAt) {}

    /** App tai xe gui GPS moi 3-5 giay. */
    @PostMapping("/locations")
    public Map<String, Boolean> report(CurrentUser user, @Valid @RequestBody LocationRequest r) {
        user.require(Roles.DRIVER, Roles.OPERATOR, Roles.ADMIN);
        boolean accepted = tracking.ingest(new TrackingService.LocationInput(r.tripId(), r.vehicleId(), r.lat(), r.lng(),
                r.speedKmh(), r.heading(), r.recordedAt()));
        return Map.of("accepted", accepted);
    }

    @GetMapping("/trips/{tripId}")
    public LocationStore.Location latest(@PathVariable long tripId) { return tracking.latest(tripId); }

    /** ETA toi cac diem dung con lai + so phut tre so voi lich. */
    @GetMapping("/trips/{tripId}/eta")
    public TrackingService.EtaView eta(@PathVariable long tripId) { return tracking.eta(tripId); }

    @GetMapping("/vehicles/nearby")
    public List<LocationStore.Nearby> nearby(@RequestParam double lat, @RequestParam double lng,
                                             @RequestParam(defaultValue = "5") double radiusKm) {
        return tracking.nearby(lat, lng, radiusKm);
    }

    /** Demo: cho xe ao chay doc tuyen. Can dang nhap (bat ky vai tro nao) de tranh bi spam. */
    @PostMapping("/simulate/{tripId}")
    public Map<Long, Double> simulate(CurrentUser user, @PathVariable long tripId,
                                      @RequestParam(defaultValue = "60") double speedup) {
        simulator.start(tripId, speedup);
        return simulator.status();
    }

    @DeleteMapping("/simulate/{tripId}")
    public Map<Long, Double> stopSimulation(CurrentUser user, @PathVariable long tripId) {
        simulator.stop(tripId);
        return simulator.status();
    }
}
