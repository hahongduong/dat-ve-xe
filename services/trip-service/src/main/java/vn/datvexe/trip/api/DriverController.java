package vn.datvexe.trip.api;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import vn.datvexe.common.export.Xlsx;
import vn.datvexe.common.web.ApiException;
import vn.datvexe.common.web.CurrentUser;
import vn.datvexe.trip.api.Dtos.*;
import vn.datvexe.trip.domain.Model.*;
import vn.datvexe.trip.domain.Repositories.TripRepo;
import vn.datvexe.trip.domain.Repositories.VehicleRepo;
import vn.datvexe.trip.service.DocumentService;
import vn.datvexe.trip.service.ExportService;
import vn.datvexe.trip.service.FleetService;
import vn.datvexe.trip.service.RideRequestService;
import vn.datvexe.trip.service.TripService;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Ung dung TAI XE: ho so, xe, tuyen, ke hoach, ngay nghi, xac nhan chay, nhan chuyen theo yeu cau, thong ke. */
@RestController
@RequestMapping("/api/driver")
@RequiredArgsConstructor
public class DriverController {
    private final FleetService fleet;
    private final TripService tripService;
    private final RideRequestService rides;
    private final ExportService export;
    private final DocumentService documents;
    private final TripRepo trips;
    private final VehicleRepo vehicles;

    @GetMapping("/me")
    public DriverView me(CurrentUser u) { return fleet.profile(u); }

    // ---- xe ----
    @PostMapping("/vehicles") @ResponseStatus(HttpStatus.CREATED)
    public VehicleView addVehicle(CurrentUser u, @Valid @RequestBody VehicleInput in) { return fleet.addVehicle(u, in); }

    @PostMapping("/vehicles/{id}/status")
    public VehicleView vehicleStatus(CurrentUser u, @PathVariable long id, @Valid @RequestBody VehicleStatusInput in) {
        return fleet.setVehicleStatus(u, id, in.status());
    }

    // ---- tuyen ----
    @GetMapping("/routes")
    public List<RouteView> routes(CurrentUser u) { return fleet.myRoutes(u); }

    @PostMapping("/routes") @ResponseStatus(HttpStatus.CREATED)
    public List<RouteView> createRoute(CurrentUser u, @Valid @RequestBody RouteInput in) { return fleet.createRoute(u, in); }

    @PutMapping("/routes/{id}")
    public RouteView updateRoute(CurrentUser u, @PathVariable long id, @Valid @RequestBody RouteInput in) { return fleet.updateRoute(u, id, in); }

    @PostMapping("/routes/{id}/active")
    public RouteView routeActive(CurrentUser u, @PathVariable long id, @RequestParam boolean value) { return fleet.setRouteActive(u, id, value); }

    // ---- ke hoach lap lai ----
    @GetMapping("/schedules")
    public List<ScheduleView> schedules(CurrentUser u) { return fleet.mySchedules(u); }

    @PostMapping("/schedules") @ResponseStatus(HttpStatus.CREATED)
    public ScheduleView createSchedule(CurrentUser u, @Valid @RequestBody ScheduleInput in) { return fleet.createSchedule(u, in); }

    @PostMapping("/schedules/{id}/active")
    public ScheduleView scheduleActive(CurrentUser u, @PathVariable long id, @RequestParam boolean value) {
        return fleet.setScheduleActive(u, id, value);
    }

    // ---- ngay nghi ----
    @GetMapping("/off-days")
    public List<OffDayView> offDays(CurrentUser u) { return fleet.myOffDays(u); }

    @PostMapping("/off-days") @ResponseStatus(HttpStatus.CREATED)
    public OffDayResult addOffDay(CurrentUser u, @Valid @RequestBody OffDayInput in) { return fleet.addOffDay(u, in); }

    @DeleteMapping("/off-days/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteOffDay(CurrentUser u, @PathVariable long id) { fleet.deleteOffDay(u, id); }

    // ---- anh giay phep lai xe ----
    /** Anh GPLX da tai len (kem du lieu anh de xem lai). Tai xe dang cho duyet van goi duoc. */
    @GetMapping("/documents")
    public List<DocumentService.DocumentView> documents(CurrentUser u) { return documents.list(fleet.me(u).getId(), true); }

    /** Tai len / thay anh: type = LICENSE_FRONT | LICENSE_BACK; data = base64 (JPG / PNG, toi da 3 MB). */
    @PutMapping("/documents/{type}")
    public DocumentService.DocumentView upload(CurrentUser u, @PathVariable String type, @Valid @RequestBody DocumentInput in) {
        return documents.upload(fleet.me(u), type.toUpperCase(), in.contentType(), in.data());
    }

    // ---- lich / chuyen ----
    @GetMapping("/plan")
    @Transactional(readOnly = true)
    public List<PlanDay> plan(CurrentUser u, @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                              @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        Driver d = fleet.me(u);
        return tripService.plan(d, from, to, vehicles.findByDriverIdOrderByIdAsc(d.getId()));
    }

    @GetMapping("/trips/{id}")
    @Transactional(readOnly = true)
    public TripView trip(CurrentUser u, @PathVariable long id) { return Dtos.view(own(u, id)); }

    @PostMapping("/trips") @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public TripView createTrip(CurrentUser u, @Valid @RequestBody AdHocTripInput in) {
        Driver d = fleet.me(u);
        return tripService.createAdHoc(d, fleet.ownRoute(d, in.routeId()), fleet.ownVehicle(d, in.vehicleId()), in);
    }

    @PatchMapping("/trips/{id}")
    @Transactional
    public TripView updateTrip(CurrentUser u, @PathVariable long id, @Valid @RequestBody TripUpdate in) {
        Driver d = fleet.me(u);
        Trip t = own(u, id);
        return tripService.update(d, t, in.vehicleId() == null ? null : fleet.ownVehicle(d, in.vehicleId()), in);
    }

    /** XAC NHAN CHAY: chuyen moi hien cho khach tim. */
    @PostMapping("/trips/{id}/confirm")
    @Transactional
    public TripView confirm(CurrentUser u, @PathVariable long id) { return tripService.confirm(fleet.me(u), own(u, id)); }

    /** status: PICKING_UP (bat dau don), RUNNING (da don du, chay), COMPLETED, OPEN (mo lai nhan khach). */
    @PostMapping("/trips/{id}/status")
    @Transactional
    public TripView status(CurrentUser u, @PathVariable long id, @RequestParam String value) { return tripService.advance(own(u, id), value); }

    @PostMapping("/trips/{id}/cancel")
    @Transactional
    public TripView cancel(CurrentUser u, @PathVariable long id, @RequestBody(required = false) Map<String, String> body) {
        return tripService.cancel(own(u, id), body == null ? null : body.get("reason"));
    }

    // ---- chuyen theo yeu cau ----
    @GetMapping("/requests/open")
    public List<RideRequestView> openRequests(CurrentUser u, @RequestParam(required = false) String province) {
        return rides.openForDriver(u, province);
    }

    @PostMapping("/requests/{id}/accept")
    public RideRequestView accept(CurrentUser u, @PathVariable long id, @Valid @RequestBody AcceptInput in) {
        return rides.accept(u, id, in.vehicleId());
    }

    /** action: PICKED_UP, COMPLETED, NO_SHOW (khach khong co mat), RELEASE (tra lai cho tai xe khac). */
    @PostMapping("/requests/{id}/{action}")
    public RideRequestView requestAction(CurrentUser u, @PathVariable long id, @PathVariable String action) {
        return rides.driverUpdate(u, id, action.toUpperCase());
    }

    // ---- thong ke ----
    @GetMapping("/export")
    public ResponseEntity<byte[]> export(CurrentUser u, @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                         @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        Driver d = fleet.me(u);
        return file("lich-chay-" + from + "_" + to + ".xlsx", export.driverWorkbook(d, from, to));
    }

    static ResponseEntity<byte[]> file(String name, byte[] bytes) {
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, Xlsx.disposition(name))
                .header(HttpHeaders.CONTENT_TYPE, Xlsx.CONTENT_TYPE).body(bytes);
    }

    private Trip own(CurrentUser u, long id) {
        Driver d = fleet.me(u);
        Trip t = trips.findById(id).orElseThrow(() -> ApiException.notFound("Chuyến"));
        if (!t.getDriver().getId().equals(d.getId())) throw ApiException.notFound("Chuyến");
        return t;
    }

}
