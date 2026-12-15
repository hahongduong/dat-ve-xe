package vn.datvexe.ridepool.api;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import vn.datvexe.common.geo.GeoPoint;
import vn.datvexe.common.security.Roles;
import vn.datvexe.common.web.CurrentUser;
import vn.datvexe.ridepool.domain.Entities.PoolVehicle;
import vn.datvexe.ridepool.domain.Repositories.VehicleRepo;
import vn.datvexe.ridepool.matching.BatchMatcher;
import vn.datvexe.ridepool.service.MatchingJob;
import vn.datvexe.ridepool.service.RidePoolService;
import vn.datvexe.ridepool.service.RidePoolService.*;
import vn.datvexe.ridepool.sim.Simulator;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/ridepool")
@RequiredArgsConstructor
public class RidePoolController {
    private final RidePoolService service;
    private final MatchingJob job;
    private final Simulator simulator;
    private final VehicleRepo vehicles;

    @GetMapping("/quote")
    public FareQuote quote(@RequestParam double pickupLat, @RequestParam double pickupLng,
                           @RequestParam double dropoffLat, @RequestParam double dropoffLng,
                           @RequestParam(defaultValue = "1") int passengers) {
        return service.quote(new GeoPoint(pickupLat, pickupLng), new GeoPoint(dropoffLat, dropoffLng), passengers);
    }

    @PostMapping("/requests") @ResponseStatus(HttpStatus.CREATED)
    public RequestView create(CurrentUser user, @RequestBody CreateRequest r) { return service.create(user, r); }

    @GetMapping("/requests/my")
    public List<RequestView> mine(CurrentUser user) { return service.mine(user); }

    @GetMapping("/requests/{id}")
    public RequestView get(CurrentUser user, @PathVariable long id) { return service.get(user, id); }

    @PostMapping("/requests/{id}/cancel")
    public RequestView cancel(CurrentUser user, @PathVariable long id) { return service.cancel(user, id); }

    @GetMapping("/trips/{id}")
    public TripView trip(@PathVariable long id) { return service.trip(id); }

    @GetMapping("/vehicles")
    public List<PoolVehicle> fleet() { return vehicles.findAll(); }

    /** Admin chay ghep ngay (khong cho chu ky) - tien demo. */
    @PostMapping("/match-now")
    public MatchingJob.RunStats matchNow(CurrentUser user) {
        user.require(Roles.ADMIN, Roles.OPERATOR);
        return job.runOnce();
    }

    /** Mo phong (cong khai): do hieu qua thuat toan tren du lieu gia lap TP.HCM. */
    @GetMapping("/simulate")
    public Simulator.Result simulate(@RequestParam(defaultValue = "1000") int requests,
                                     @RequestParam(defaultValue = "60") int windowMinutes,
                                     @RequestParam(defaultValue = "30") int batchSeconds,
                                     @RequestParam(defaultValue = "GREEDY") BatchMatcher.Strategy strategy,
                                     @RequestParam(defaultValue = "42") long seed) {
        return simulator.run(new Simulator.Params(requests, windowMinutes, batchSeconds, strategy, seed));
    }

    /** So sanh chien luoc: ghep ngay vs ghep theo lo, greedy vs Hungarian - cung 1 bo du lieu. */
    @GetMapping("/simulate/compare")
    public Map<String, Simulator.Metrics> compare(@RequestParam(defaultValue = "1000") int requests,
                                                  @RequestParam(defaultValue = "60") int windowMinutes,
                                                  @RequestParam(defaultValue = "42") long seed) {
        Map<String, Simulator.Metrics> out = new LinkedHashMap<>();
        out.put("GREEDY_ghep_ngay", run(requests, windowMinutes, 0, BatchMatcher.Strategy.GREEDY, seed));
        out.put("GREEDY_lo_30s", run(requests, windowMinutes, 30, BatchMatcher.Strategy.GREEDY, seed));
        out.put("HUNGARIAN_lo_30s", run(requests, windowMinutes, 30, BatchMatcher.Strategy.HUNGARIAN, seed));
        out.put("HUNGARIAN_lo_120s", run(requests, windowMinutes, 120, BatchMatcher.Strategy.HUNGARIAN, seed));
        return out;
    }

    private Simulator.Metrics run(int n, int w, int b, BatchMatcher.Strategy s, long seed) {
        return simulator.run(new Simulator.Params(n, w, b, s, seed)).metrics();
    }
}
