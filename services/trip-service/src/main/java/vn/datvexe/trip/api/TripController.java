package vn.datvexe.trip.api;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import vn.datvexe.common.web.CurrentUser;
import vn.datvexe.trip.api.TripDtos.*;
import vn.datvexe.trip.domain.Repositories.OperatorRepo;
import vn.datvexe.trip.domain.Repositories.StopRepo;
import vn.datvexe.trip.domain.Operator;
import vn.datvexe.trip.domain.Stop;
import vn.datvexe.trip.service.ManagementService;
import vn.datvexe.trip.service.TripQueryService;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequiredArgsConstructor
public class TripController {
    private final TripQueryService query;
    private final ManagementService mgmt;
    private final StopRepo stops;
    private final OperatorRepo operators;

    // ---------- cong khai ----------
    @GetMapping("/api/trips/search")
    public List<TripSearchResult> search(@RequestParam(required = false) String fromProvince,
                                         @RequestParam(required = false) String toProvince,
                                         @RequestParam(required = false) Long fromStopId,
                                         @RequestParam(required = false) Long toStopId,
                                         @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return query.search(fromProvince, toProvince, fromStopId, toStopId, date);
    }

    /** Dung boi booking-service (Feign), tracking-service (ETA) va client. */
    @GetMapping("/api/trips/{id}")
    public TripDetail detail(@PathVariable long id) { return query.detail(id); }

    /** Dung boi booking-service (Feign) de lay gia khi tao don. */
    @GetMapping("/api/trips/{id}/quote")
    public QuoteView quote(@PathVariable long id, @RequestParam int from, @RequestParam int to) {
        return query.quote(id, from, to);
    }

    @GetMapping("/api/stops")
    public List<Stop> stops() { return stops.findAll(); }

    @GetMapping("/api/operators")
    public List<Operator> operators() { return operators.findAll(); }

    // ---------- quan tri (OPERATOR / ADMIN) ----------
    @PostMapping("/api/stops") @ResponseStatus(HttpStatus.CREATED)
    public IdView createStop(CurrentUser u, @Valid @RequestBody CreateStop r) { return mgmt.createStop(u, r); }

    @PostMapping("/api/routes") @ResponseStatus(HttpStatus.CREATED)
    public IdView createRoute(CurrentUser u, @Valid @RequestBody CreateRoute r) { return mgmt.createRoute(u, r); }

    @PostMapping("/api/buses") @ResponseStatus(HttpStatus.CREATED)
    public IdView createBus(CurrentUser u, @Valid @RequestBody CreateBus r) { return mgmt.createBus(u, r); }

    @PostMapping("/api/schedules") @ResponseStatus(HttpStatus.CREATED)
    public IdView createSchedule(CurrentUser u, @Valid @RequestBody CreateSchedule r) { return mgmt.createSchedule(u, r); }

    @PostMapping("/api/trips/{id}/cancel") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(CurrentUser u, @PathVariable long id) { mgmt.cancelTrip(u, id); }
}
