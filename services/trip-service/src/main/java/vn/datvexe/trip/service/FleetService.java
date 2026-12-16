package vn.datvexe.trip.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.datvexe.common.fleet.LicenseRules;
import vn.datvexe.common.fleet.VehicleType;
import vn.datvexe.common.security.Roles;
import vn.datvexe.common.web.ApiException;
import vn.datvexe.common.web.CurrentUser;
import vn.datvexe.trip.api.Dtos;
import vn.datvexe.trip.api.Dtos.*;
import vn.datvexe.trip.domain.Model.*;
import vn.datvexe.trip.domain.Repositories.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Tai xe tu quan ly: ho so, xe, tuyen quen chay, ke hoach lap lai, ngay nghi.
 * Moi thao tac chi tren du lieu cua chinh tai xe (driverId lay tu JWT, khong tin client).
 */
@Service
@RequiredArgsConstructor
public class FleetService {
    static final ZoneId VN = ZoneId.of("Asia/Ho_Chi_Minh");
    private final DriverRepo drivers;
    private final VehicleRepo vehicles;
    private final RouteRepo routes;
    private final AreaRepo areas;
    private final ScheduleRepo schedules;
    private final OffDayRepo offDays;
    private final TripService tripService;

    /** Tai xe dang dang nhap. ADMIN khong co ho so tai xe. */
    public Driver me(CurrentUser u) {
        u.require(Roles.DRIVER);
        return drivers.findByUserId(u.id()).orElseThrow(() -> ApiException.notFound("Hồ sơ tài xế"));
    }

    public DriverView profile(CurrentUser u) {
        Driver d = me(u);
        return Dtos.view(d, vehicles.findByDriverIdOrderByIdAsc(d.getId()));
    }

    // ---------------- xe ----------------
    @Transactional
    public VehicleView addVehicle(CurrentUser u, VehicleInput in) {
        Driver d = me(u);
        return Dtos.view(createVehicle(d, in), d);
    }

    /** Dung chung cho dang ky tai xe (InternalController) va them xe. */
    @Transactional
    public Vehicle createVehicle(Driver d, VehicleInput in) {
        VehicleType type;
        try { type = VehicleType.parse(in.type()); } catch (IllegalArgumentException e) { throw ApiException.badRequest("INVALID_TYPE", "Loại xe không hợp lệ"); }
        String plate = normalizePlate(in.plate());
        if (vehicles.existsByPlateIgnoreCase(plate)) throw ApiException.conflict("PLATE_TAKEN", "Biển số " + plate + " đã được đăng ký");
        LocalDate today = LocalDate.now(VN);
        String issue = LicenseRules.check(d.getLicenseClass(), d.getLicenseExpiry(), type.seats, today);
        if (issue != null) throw ApiException.badRequest("LICENSE_NOT_MATCH", issue);
        if (in.registrationExpiry().isBefore(today)) throw ApiException.badRequest("REGISTRATION_EXPIRED", "Xe đã hết hạn đăng kiểm");
        if (in.insuranceExpiry().isBefore(today)) throw ApiException.badRequest("INSURANCE_EXPIRED", "Xe đã hết hạn bảo hiểm");
        Vehicle v = new Vehicle();
        v.setDriverId(d.getId());
        v.setPlate(plate);
        v.setType(type.name());
        v.setSeatCount(type.seats);
        v.setBrandModel(in.brandModel().trim());
        v.setColor(in.color());
        v.setManufactureYear(in.manufactureYear());
        v.setRegistrationExpiry(in.registrationExpiry());
        v.setInsuranceExpiry(in.insuranceExpiry());
        v.setAmenities(in.amenities() == null ? null : String.join(",", in.amenities()));
        return vehicles.save(v);
    }

    @Transactional
    public VehicleView setVehicleStatus(CurrentUser u, long id, String status) {
        Driver d = me(u);
        Vehicle v = ownVehicle(d, id);
        v.setStatus(status);
        return Dtos.view(v, d);
    }

    /** Bien so viet hoa, bo khoang trang: "30e 123.45" -> "30E-123.45". */
    static String normalizePlate(String p) {
        String s = p.trim().toUpperCase().replaceAll("\\s+", "");
        if (!s.matches("^\\d{2}[A-Z]{1,2}\\d?-?\\d{3}\\.?\\d{2}$")) throw ApiException.badRequest("INVALID_PLATE", "Biển số không hợp lệ (ví dụ 30E-123.45)");
        if (!s.contains("-")) s = s.replaceFirst("^(\\d{2}[A-Z]{1,2}\\d?)", "$1-");
        return s;
    }

    public Vehicle ownVehicle(Driver d, long id) {
        Vehicle v = vehicles.findById(id).orElseThrow(() -> ApiException.notFound("Xe"));
        if (!v.getDriverId().equals(d.getId())) throw ApiException.notFound("Xe");
        return v;
    }

    // ---------------- tuyen ----------------
    public List<RouteView> myRoutes(CurrentUser u) {
        return routes.findByDriverIdOrderByIdAsc(me(u).getId()).stream().map(Dtos::view).toList();
    }

    @Transactional
    public List<RouteView> createRoute(CurrentUser u, RouteInput in) {
        Driver d = me(u);
        if (in.originProvince().equals(in.destinationProvince())) {
            throw ApiException.badRequest("INVALID_ROUTE", "Tỉnh đi và tỉnh đến phải khác nhau");
        }
        Route r = buildRoute(d, in.originProvince(), in.destinationProvince(), in, in.pickupAreas(), in.dropoffAreas());
        if (!in.createReturn()) return List.of(Dtos.view(r));
        Route back = buildRoute(d, in.destinationProvince(), in.originProvince(), in, in.dropoffAreas(), in.pickupAreas());
        return List.of(Dtos.view(r), Dtos.view(back));
    }

    @Transactional
    public RouteView updateRoute(CurrentUser u, long id, RouteInput in) {
        Driver d = me(u);
        Route r = ownRoute(d, id);
        r.setDistanceKm(in.distanceKm()); r.setDurationMinutes(in.durationMinutes());
        r.setSeatPrice(in.seatPrice()); r.setWholeCarPrice(in.wholeCarPrice());
        r.getAreas().clear();
        routes.flush();
        addAreas(r, in.pickupAreas(), RouteArea.PICKUP, r.getOriginProvince());
        addAreas(r, in.dropoffAreas(), RouteArea.DROPOFF, r.getDestinationProvince());
        return Dtos.view(r);
    }

    @Transactional
    public RouteView setRouteActive(CurrentUser u, long id, boolean active) {
        Route r = ownRoute(me(u), id);
        r.setActive(active);
        return Dtos.view(r);
    }

    private Route buildRoute(Driver d, String from, String to, RouteInput in, List<RouteAreaInput> pick, List<RouteAreaInput> drop) {
        Route r = new Route();
        r.setDriverId(d.getId());
        r.setOriginProvince(from);
        r.setDestinationProvince(to);
        r.setDistanceKm(in.distanceKm());
        r.setDurationMinutes(in.durationMinutes());
        r.setSeatPrice(in.seatPrice());
        r.setWholeCarPrice(in.wholeCarPrice());
        addAreas(r, pick, RouteArea.PICKUP, from);
        addAreas(r, drop, RouteArea.DROPOFF, to);
        return routes.save(r);
    }

    private void addAreas(Route r, List<RouteAreaInput> list, String side, String province) {
        Set<Long> seen = new HashSet<>();
        for (RouteAreaInput in : list) {
            if (!seen.add(in.areaId())) continue;
            Area a = areas.findById(in.areaId()).orElseThrow(() -> ApiException.notFound("Khu vực " + in.areaId()));
            if (!a.getProvince().equals(province)) {
                throw ApiException.badRequest("AREA_NOT_IN_PROVINCE", "Khu vực " + a.getName() + " không thuộc " + province);
            }
            RouteArea ra = new RouteArea();
            ra.setRoute(r); ra.setArea(a); ra.setSide(side);
            ra.setSurcharge(in.surcharge() == null ? BigDecimal.ZERO : in.surcharge());
            r.getAreas().add(ra);
        }
    }

    public Route ownRoute(Driver d, long id) {
        Route r = routes.findById(id).orElseThrow(() -> ApiException.notFound("Tuyến"));
        if (!r.getDriverId().equals(d.getId())) throw ApiException.notFound("Tuyến");
        return r;
    }

    // ---------------- ke hoach lap lai ----------------
    public List<ScheduleView> mySchedules(CurrentUser u) {
        return schedules.findByDriverIdOrderByDepartureTimeAsc(me(u).getId()).stream().map(Dtos::view).toList();
    }

    @Transactional
    public ScheduleView createSchedule(CurrentUser u, ScheduleInput in) {
        Driver d = me(u);
        Route r = ownRoute(d, in.routeId());
        Vehicle v = ownVehicle(d, in.vehicleId());
        // 2 ke hoach cua cung tai xe khong duoc chong gio nhau tren cung thu
        for (Schedule other : schedules.findByDriverIdOrderByDepartureTimeAsc(d.getId())) {
            if (!other.isActive() || (other.getDaysOfWeek() & in.daysOfWeek()) == 0) continue;
            int a = in.departureTime().toSecondOfDay() / 60, b = other.getDepartureTime().toSecondOfDay() / 60;
            int busyA = r.getDurationMinutes() + 60, busyB = other.getRoute().getDurationMinutes() + 60;
            if (a < b + busyB && b < a + busyA) {
                throw ApiException.conflict("SCHEDULE_OVERLAP", "Trùng giờ với kế hoạch " + other.getRoute().name() + " lúc "
                        + other.getDepartureTime() + " (cần cách nhau ít nhất thời gian chạy + 1 giờ)");
            }
        }
        Schedule s = new Schedule();
        s.setDriverId(d.getId()); s.setRoute(r); s.setVehicle(v);
        s.setDepartureTime(in.departureTime()); s.setDaysOfWeek(in.daysOfWeek());
        schedules.save(s);
        tripService.generateFor(s);
        return Dtos.view(s);
    }

    @Transactional
    public ScheduleView setScheduleActive(CurrentUser u, long id, boolean active) {
        Driver d = me(u);
        Schedule s = schedules.findById(id).filter(x -> x.getDriverId().equals(d.getId())).orElseThrow(() -> ApiException.notFound("Kế hoạch"));
        s.setActive(active);
        if (active) tripService.generateFor(s);
        else tripService.removePlannedOf(s.getId()); // chuyen du kien chua xac nhan cua ke hoach nay bi xoa
        return Dtos.view(s);
    }

    // ---------------- ngay nghi ----------------
    public List<OffDayView> myOffDays(CurrentUser u) {
        Driver d = me(u);
        return offDays.findByDriverIdAndToDateGreaterThanEqualOrderByFromDateAsc(d.getId(), LocalDate.now(VN).minusDays(30)).stream()
                .map(o -> Dtos.view(o, plateOf(o.getVehicleId()))).toList();
    }

    /**
     * Dang ky nghi: tai xe nghi (vehicleId null) hoac 1 xe nghi. Chuyen du kien trong khoang bi xoa;
     * chuyen da mo ban bi HUY (khach duoc hoan tien qua su kien trip.cancelled).
     */
    @Transactional
    public OffDayResult addOffDay(CurrentUser u, OffDayInput in) {
        Driver d = me(u);
        if (in.toDate().isBefore(in.fromDate())) throw ApiException.badRequest("INVALID_RANGE", "Ngày kết thúc trước ngày bắt đầu");
        if (in.toDate().isAfter(LocalDate.now(VN).plusDays(365))) {
            throw ApiException.badRequest("INVALID_RANGE", "Chỉ đăng ký nghỉ trong vòng 1 năm tới");
        }
        if (in.vehicleId() != null) ownVehicle(d, in.vehicleId());
        OffDay o = new OffDay();
        o.setDriverId(d.getId()); o.setVehicleId(in.vehicleId());
        o.setFromDate(in.fromDate()); o.setToDate(in.toDate()); o.setReason(in.reason());
        offDays.save(o);
        int[] r = tripService.applyOffDay(d, o);
        return new OffDayResult(Dtos.view(o, plateOf(o.getVehicleId())), r[0], r[1]);
    }

    @Transactional
    public void deleteOffDay(CurrentUser u, long id) {
        Driver d = me(u);
        OffDay o = offDays.findById(id).filter(x -> x.getDriverId().equals(d.getId())).orElseThrow(() -> ApiException.notFound("Ngày nghỉ"));
        offDays.delete(o);
        offDays.flush();
        // nghi xong -> sinh lai chuyen du kien cho nhung ngay do
        schedules.findByDriverIdOrderByDepartureTimeAsc(d.getId()).stream().filter(Schedule::isActive).forEach(tripService::generateFor);
    }

    private String plateOf(Long vehicleId) {
        return vehicleId == null ? null : vehicles.findById(vehicleId).map(Vehicle::getPlate).orElse(null);
    }

    // ---------------- noi bo: dang ky tai xe ----------------
    @Transactional
    public long register(NewDriver in) {
        if (!LicenseRules.isKnown(in.licenseClass())) {
            throw ApiException.badRequest("INVALID_LICENSE", "Hạng GPLX không hợp lệ hoặc không được hành nghề kinh doanh vận tải (B1)");
        }
        if (in.licenseExpiry().isBefore(LocalDate.now(VN))) throw ApiException.badRequest("LICENSE_EXPIRED", "GPLX đã hết hạn");
        if (!in.licenseNumber().matches("^\\d{12}$")) throw ApiException.badRequest("INVALID_LICENSE_NO", "Số GPLX gồm 12 chữ số");
        if (drivers.existsByLicenseNumber(in.licenseNumber())) throw ApiException.conflict("LICENSE_TAKEN", "Số GPLX đã được đăng ký");
        if (drivers.findByUserId(in.userId()).isPresent()) throw ApiException.conflict("DRIVER_EXISTS", "Tài khoản đã có hồ sơ tài xế");
        Driver d = new Driver();
        d.setUserId(in.userId()); d.setFullName(in.fullName()); d.setPhone(in.phone());
        d.setLicenseClass(in.licenseClass()); d.setLicenseNumber(in.licenseNumber()); d.setLicenseExpiry(in.licenseExpiry());
        d.setStatus(Driver.PENDING);
        d.setCreatedAt(Instant.now());
        drivers.save(d);
        if (in.vehicle() != null) createVehicle(d, in.vehicle());
        return d.getId();
    }
}
