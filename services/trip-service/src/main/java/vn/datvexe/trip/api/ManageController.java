package vn.datvexe.trip.api;

import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import vn.datvexe.common.security.Roles;
import vn.datvexe.common.web.ApiException;
import vn.datvexe.common.web.CurrentUser;
import vn.datvexe.trip.domain.*;
import vn.datvexe.trip.domain.Repositories.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;

/**
 * API doc du lieu cho trang quan tri (/api/manage/**, luon can dang nhap).
 * OPERATOR chi thay du lieu nha xe minh; ADMIN thay toan san.
 */
@RestController
@RequestMapping("/api/manage")
@RequiredArgsConstructor
public class ManageController {
    private static final ZoneId VN = ZoneId.of("Asia/Ho_Chi_Minh");

    private final RouteRepo routes;
    private final BusRepo buses;
    private final ScheduleRepo schedules;
    private final TripRepo trips;

    public record RouteStopView(int order, long stopId, String name, String province, int minutesFromStart, double kmFromStart) {}
    public record RouteView(long id, long operatorId, String code, String name, BigDecimal pricePerKm, List<RouteStopView> stops) {}
    public record BusView(long id, long operatorId, String plate, String type, int seatCount) {}
    public record ScheduleView(long id, long routeId, String routeName, long busId, String busPlate, LocalTime departureTime, boolean active) {}
    public record TripAdminView(long id, long routeId, String routeName, long operatorId, String busPlate, Instant departureTime,
                                int seatCount, String status) {}

    @GetMapping("/routes")
    @Transactional(readOnly = true)
    public List<RouteView> routes(CurrentUser u) {
        Long op = scope(u);
        return (op == null ? routes.findAll() : routes.findByOperatorId(op)).stream().map(ManageController::view).toList();
    }

    @GetMapping("/buses")
    public List<BusView> buses(CurrentUser u) {
        Long op = scope(u);
        return (op == null ? buses.findAll() : buses.findByOperatorId(op)).stream()
                .map(b -> new BusView(b.getId(), b.getOperatorId(), b.getPlate(), b.getType(), b.getSeatCount())).toList();
    }

    @GetMapping("/schedules")
    public List<ScheduleView> schedules(CurrentUser u) {
        Long op = scope(u);
        return (op == null ? schedules.findAllByOrderByIdAsc() : schedules.findByRouteOperatorIdOrderByIdAsc(op)).stream()
                .map(ManageController::view).toList();
    }

    /** Bat / tat lich: lich tat thi khong sinh them chuyen moi (chuyen da sinh giu nguyen). */
    @PostMapping("/schedules/{id}/active")
    @Transactional
    public ScheduleView setActive(CurrentUser u, @PathVariable long id, @RequestParam boolean value) {
        Long op = scope(u);
        Schedule s = schedules.findById(id).orElseThrow(() -> ApiException.notFound("Lich chay"));
        if (op != null && !op.equals(s.getRoute().getOperatorId())) throw ApiException.forbidden("Khong phai lich cua nha xe ban");
        s.setActive(value);
        return view(s);
    }

    /** Chuyen trong 1 ngay (gio Viet Nam). */
    @GetMapping("/trips")
    public List<TripAdminView> trips(CurrentUser u, @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        Long op = readScope(u); // tai xe cung xem duoc chuyen cua nha xe minh (chi doc)
        Instant a = date.atStartOfDay(VN).toInstant(), b = date.plusDays(1).atStartOfDay(VN).toInstant();
        return trips.findForManagement(a, b, op).stream()
                .map(t -> new TripAdminView(t.getId(), t.getRoute().getId(), t.getRoute().getName(), t.getOperatorId(),
                        t.getBus().getPlate(), t.getDepartureTime(), t.getSeatCount(), t.getStatus()))
                .toList();
    }

    /** Doc danh sach chuyen: them ca TAI XE (thuoc 1 nha xe), van loc theo operatorId. */
    private static Long readScope(CurrentUser u) {
        if (u.has(Roles.DRIVER) && !u.has(Roles.ADMIN) && !u.has(Roles.OPERATOR)) {
            if (u.operatorId() == null) throw ApiException.forbidden("Tai xe chua gan nha xe");
            return u.operatorId();
        }
        return scope(u);
    }

    /** null = toan san (ADMIN), con lai = operatorId cua nhan vien nha xe. */
    private static Long scope(CurrentUser u) {
        u.require(Roles.OPERATOR, Roles.ADMIN);
        if (u.has(Roles.ADMIN)) return null;
        if (u.operatorId() == null) throw ApiException.forbidden("Tai khoan chua gan nha xe");
        return u.operatorId();
    }

    private static RouteView view(Route r) {
        return new RouteView(r.getId(), r.getOperatorId(), r.getCode(), r.getName(), r.getPricePerKm(),
                r.getStops().stream().map(rs -> new RouteStopView(rs.getStopOrder(), rs.getStop().getId(), rs.getStop().getName(),
                        rs.getStop().getProvince(), rs.getMinutesFromStart(), rs.getKmFromStart())).toList());
    }

    private static ScheduleView view(Schedule s) {
        return new ScheduleView(s.getId(), s.getRoute().getId(), s.getRoute().getName(), s.getBus().getId(), s.getBus().getPlate(),
                s.getDepartureTime(), s.isActive());
    }
}
