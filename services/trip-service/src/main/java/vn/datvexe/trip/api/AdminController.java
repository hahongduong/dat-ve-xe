package vn.datvexe.trip.api;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import vn.datvexe.common.security.Roles;
import vn.datvexe.common.web.ApiException;
import vn.datvexe.common.web.CurrentUser;
import vn.datvexe.trip.api.Dtos.*;
import vn.datvexe.trip.domain.Model.*;
import vn.datvexe.trip.domain.Repositories.*;
import vn.datvexe.trip.service.DocumentService;
import vn.datvexe.trip.service.ExportService;
import vn.datvexe.trip.service.FleetService;
import vn.datvexe.trip.service.TripService;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

/** Quan tri vien: danh muc khu vuc, ho so tai xe (xem GPLX truoc khi duyet), giam sat chuyen, xuat thong ke. */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {
    static final ZoneId VN = ZoneId.of("Asia/Ho_Chi_Minh");
    private final AreaRepo areas;
    private final DriverRepo drivers;
    private final VehicleRepo vehicles;
    private final TripRepo trips;
    private final RideRequestRepo requests;
    private final TripService tripService;
    private final ExportService export;
    private final DocumentService documents;

    @GetMapping("/areas")
    public List<AreaView> areas(CurrentUser u) {
        u.require(Roles.ADMIN);
        return areas.findAllByOrderByProvinceAscIdAsc().stream().map(Dtos::view).toList();
    }

    @PostMapping("/areas") @ResponseStatus(HttpStatus.CREATED)
    public AreaView createArea(CurrentUser u, @Valid @RequestBody AreaInput in) {
        u.require(Roles.ADMIN);
        Area a = new Area();
        apply(a, in);
        return Dtos.view(areas.save(a));
    }

    @PutMapping("/areas/{id}")
    @Transactional
    public AreaView updateArea(CurrentUser u, @PathVariable long id, @Valid @RequestBody AreaInput in) {
        u.require(Roles.ADMIN);
        Area a = areas.findById(id).orElseThrow(() -> ApiException.notFound("Khu vực"));
        apply(a, in);
        return Dtos.view(a);
    }

    private static void apply(Area a, AreaInput in) {
        a.setProvince(in.province().trim()); a.setName(in.name().trim()); a.setDescription(in.description());
        a.setLat(in.lat()); a.setLng(in.lng());
        if (in.active() != null) a.setActive(in.active());
    }

    @GetMapping("/drivers")
    @Transactional(readOnly = true)
    public List<DriverView> drivers(CurrentUser u, @RequestParam(required = false) String status) {
        u.require(Roles.ADMIN);
        List<Driver> list = status == null || status.isBlank() ? drivers.findAllByOrderByIdDesc() : drivers.findByStatusOrderByIdDesc(status);
        return list.stream().map(d -> Dtos.view(d, vehicles.findByDriverIdOrderByIdAsc(d.getId()))).toList();
    }

    /** Anh 2 mat GPLX cua tai xe de doi chieu voi so GPLX, hang, han khai bao. */
    @GetMapping("/drivers/{id}/documents")
    public List<DocumentService.DocumentView> driverDocuments(CurrentUser u, @PathVariable long id) {
        u.require(Roles.ADMIN);
        return documents.list(id, true);
    }

    @GetMapping("/trips")
    @Transactional(readOnly = true)
    public List<TripView> trips(CurrentUser u, @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        u.require(Roles.ADMIN);
        return trips.inRange(date.atStartOfDay(VN).toInstant(), date.plusDays(1).atStartOfDay(VN).toInstant(), null).stream()
                .filter(t -> !Trip.PLANNED.equals(t.getStatus())).map(Dtos::view).toList();
    }

    @GetMapping("/requests")
    @Transactional(readOnly = true)
    public List<RideRequestView> requests(CurrentUser u, @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        u.require(Roles.ADMIN);
        return requests.inRange(date.atStartOfDay(VN).toInstant(), date.plusDays(1).atStartOfDay(VN).toInstant()).stream()
                .map(r -> Dtos.view(r, true)).toList();
    }

    /** Quan tri vien huy 1 chuyen vi pham (vd tai xe khong den). Khach duoc hoan tien. */
    @PostMapping("/trips/{id}/cancel")
    @Transactional
    public TripView cancel(CurrentUser u, @PathVariable long id, @RequestBody(required = false) Map<String, String> body) {
        u.require(Roles.ADMIN);
        Trip t = trips.findById(id).orElseThrow(() -> ApiException.notFound("Chuyến"));
        return tripService.cancel(t, "Quản trị viên hủy" + (body != null && body.get("reason") != null ? ": " + body.get("reason") : ""));
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> export(CurrentUser u, @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                         @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        u.require(Roles.ADMIN);
        return DriverController.file("thong-ke-van-hanh-" + from + "_" + to + ".xlsx", export.adminWorkbook(from, to));
    }
}
