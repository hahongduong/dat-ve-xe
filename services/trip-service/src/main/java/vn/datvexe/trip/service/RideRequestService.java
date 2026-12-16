package vn.datvexe.trip.service;

import lombok.RequiredArgsConstructor;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.datvexe.common.fleet.LicenseRules;
import vn.datvexe.common.geo.GeoPoint;
import vn.datvexe.common.security.Roles;
import vn.datvexe.common.web.ApiException;
import vn.datvexe.common.web.CurrentUser;
import vn.datvexe.trip.api.Dtos;
import vn.datvexe.trip.api.Dtos.*;
import vn.datvexe.trip.domain.Model.*;
import vn.datvexe.trip.domain.Repositories.*;

import java.math.BigDecimal;
import java.time.*;
import java.util.List;

/**
 * DAT XE THEO YEU CAU (chuyen don le). Khong ghep tu dong:
 *   khach dang yeu cau (OPEN) -> tai xe xem danh sach, tu bam NHAN (ACCEPTED) -> DA DON (PICKED_UP) -> HOAN THANH.
 * Hai tai xe bam nhan cung luc: optimistic lock (@Version) -> chi 1 nguoi thang.
 *
 * Chong yeu cau ao:
 *   - moi tai khoan toi da 2 yeu cau dang mo / dang chay;
 *   - moi IP toi da N yeu cau / gio (nhieu tai khoan ao tren 1 may);
 *   - huy sau khi tai xe da nhan qua 3 lan / 7 ngay -> tam khoa dang yeu cau.
 */
@Service
@RequiredArgsConstructor
public class RideRequestService {
    static final ZoneId VN = ZoneId.of("Asia/Ho_Chi_Minh");
    static final List<String> ACTIVE = List.of(RideRequest.OPEN, RideRequest.ACCEPTED, RideRequest.PICKED_UP);
    static final int MAX_ACTIVE_PER_USER = 2, MAX_PER_IP_PER_HOUR = 6, MAX_LATE_CANCELS_PER_WEEK = 3;

    private final RideRequestRepo requests;
    private final AreaRepo areas;
    private final VehicleRepo vehicles;
    private final PricingService pricing;
    private final TripService trips;
    private final FleetService fleet;

    public Estimate estimate(long pickupAreaId, long dropoffAreaId, int passengers, boolean privateCar, LocalDate date) {
        Area a = area(pickupAreaId), b = area(dropoffAreaId);
        double km = PricingService.roadKm(new GeoPoint(a.getLat(), a.getLng()), new GeoPoint(b.getLat(), b.getLng()));
        BigDecimal p = pricing.suggest(km, passengers, privateCar, date == null ? LocalDate.now(VN) : date);
        BigDecimal min = p.multiply(new BigDecimal("0.8")).setScale(-4, java.math.RoundingMode.CEILING);
        return new Estimate(km, p, min, (int) Math.round(km / 50.0 * 60) + 15);
    }

    @Transactional
    public RideRequestView create(CurrentUser u, RideRequestInput in, String ip) {
        u.require(Roles.CUSTOMER);
        if (requests.countByUserIdAndStatusIn(u.id(), ACTIVE) >= MAX_ACTIVE_PER_USER) {
            throw ApiException.conflict("TOO_MANY_REQUESTS", "Bạn đang có " + MAX_ACTIVE_PER_USER + " yêu cầu chưa hoàn thành. Hủy bớt hoặc chờ chuyến xong.");
        }
        if (ip != null && requests.countByCreatedIpAndCreatedAtAfter(ip, Instant.now().minus(Duration.ofHours(1))) >= MAX_PER_IP_PER_HOUR) {
            throw new ApiException(429, "IP_RATE_LIMIT", "Quá nhiều yêu cầu đặt xe từ mạng của bạn. Vui lòng thử lại sau.");
        }
        if (requests.countByUserIdAndStatusAndCancelReasonAndCreatedAtAfter(u.id(), RideRequest.CANCELLED, "CUSTOMER_CANCELLED_AFTER_ACCEPT",
                Instant.now().minus(Duration.ofDays(7))) >= MAX_LATE_CANCELS_PER_WEEK) {
            throw ApiException.forbidden("Bạn đã hủy nhiều chuyến sau khi tài xế nhận. Tạm khóa đặt xe theo yêu cầu 7 ngày.");
        }
        Instant now = Instant.now();
        if (in.departureTime().isBefore(now.plus(Duration.ofMinutes(30))) || in.departureTime().isAfter(now.plus(Duration.ofDays(7)))) {
            throw ApiException.badRequest("INVALID_TIME", "Giờ đón phải sau hiện tại ít nhất 30 phút và trong vòng 7 ngày");
        }
        if (in.pickupAreaId().equals(in.dropoffAreaId())) throw ApiException.badRequest("SAME_AREA", "Điểm đón và điểm trả trùng khu vực");
        Estimate est = estimate(in.pickupAreaId(), in.dropoffAreaId(), in.passengers(), in.privateCar(), LocalDate.ofInstant(in.departureTime(), VN));
        BigDecimal price = in.price() == null ? est.suggestedPrice() : in.price();
        if (price.compareTo(est.minPrice()) < 0) {
            throw ApiException.badRequest("PRICE_TOO_LOW", "Giá đề xuất quá thấp, tối thiểu " + est.minPrice().toPlainString() + "đ");
        }
        RideRequest r = new RideRequest();
        r.setUserId(u.id());
        r.setContactName(in.contactName().trim());
        r.setContactPhone(in.contactPhone().trim());
        r.setPickupArea(area(in.pickupAreaId())); r.setPickupAddress(in.pickupAddress().trim());
        r.setDropoffArea(area(in.dropoffAreaId())); r.setDropoffAddress(in.dropoffAddress().trim());
        r.setDepartureTime(in.departureTime());
        r.setPassengers(in.passengers());
        r.setPrivateCar(in.privateCar());
        r.setDistanceKm(est.distanceKm());
        r.setPrice(price);
        r.setNote(in.note());
        r.setCreatedIp(ip);
        return Dtos.view(requests.save(r), true);
    }

    public List<RideRequestView> mine(CurrentUser u) {
        return requests.findByUserIdOrderByCreatedAtDesc(u.id()).stream().limit(50).map(r -> Dtos.view(r, true)).toList();
    }

    public RideRequestView get(CurrentUser u, long id) {
        RideRequest r = req(id);
        boolean owner = r.getUserId() == u.id();
        boolean myDriver = u.has(Roles.DRIVER) && r.getDriver() != null && r.getDriver().getUserId() == u.id();
        if (!owner && !myDriver && !u.has(Roles.ADMIN)) {
            if (u.has(Roles.DRIVER) && RideRequest.OPEN.equals(r.getStatus())) return Dtos.view(r, false);
            throw ApiException.notFound("Yêu cầu");
        }
        return Dtos.view(r, true);
    }

    @Transactional
    public RideRequestView cancelByCustomer(CurrentUser u, long id) {
        RideRequest r = req(id);
        if (r.getUserId() != u.id()) throw ApiException.notFound("Yêu cầu");
        switch (r.getStatus()) {
            case RideRequest.OPEN -> { r.setStatus(RideRequest.CANCELLED); r.setCancelReason("CUSTOMER_CANCELLED"); }
            case RideRequest.ACCEPTED -> { r.setStatus(RideRequest.CANCELLED); r.setCancelReason("CUSTOMER_CANCELLED_AFTER_ACCEPT"); }
            default -> throw ApiException.conflict("NOT_CANCELLABLE", "Không hủy được yêu cầu ở trạng thái này");
        }
        return Dtos.view(r, true);
    }

    // --------------------- phia tai xe ---------------------
    /** Yeu cau dang cho tai xe trong 3 ngay toi, loc theo tinh don (tuy chon) va so khach xe cua tai xe cho duoc. */
    public List<RideRequestView> openForDriver(CurrentUser u, String province) {
        Driver d = fleet.me(u);
        int maxSeats = vehicles.findByDriverIdOrderByIdAsc(d.getId()).stream().filter(v -> "ACTIVE".equals(v.getStatus()))
                .mapToInt(Vehicle::getSeatCount).max().orElse(0);
        Instant now = Instant.now();
        return requests.openBetween(now, now.plus(Duration.ofDays(3))).stream()
                .filter(r -> province == null || province.isBlank() || province.equals(r.getPickupArea().getProvince())
                        || province.equals(r.getDropoffArea().getProvince()))
                .filter(r -> r.getPassengers() <= maxSeats)
                .map(r -> Dtos.view(r, false)).toList();
    }

    @Transactional
    public RideRequestView accept(CurrentUser u, long id, long vehicleId) {
        Driver d = fleet.me(u);
        if (!Driver.ACTIVE.equals(d.getStatus())) throw ApiException.forbidden("Hồ sơ tài xế chưa được duyệt hoặc đang bị khóa");
        RideRequest r = req(id);
        if (!RideRequest.OPEN.equals(r.getStatus())) throw ApiException.conflict("ALREADY_TAKEN", "Yêu cầu đã có tài xế khác nhận hoặc đã hủy");
        Vehicle v = fleet.ownVehicle(d, vehicleId);
        LocalDate day = LocalDate.ofInstant(r.getDepartureTime(), VN);
        if (v.getSeatCount() < r.getPassengers()) throw ApiException.conflict("NOT_ENOUGH_SEATS", "Xe không đủ chỗ cho " + r.getPassengers() + " khách");
        String issue = LicenseRules.check(d.getLicenseClass(), d.getLicenseExpiry(), v.getSeatCount(), day);
        if (issue != null) throw ApiException.conflict("LICENSE_NOT_MATCH", issue);
        if (!"ACTIVE".equals(v.getStatus())) throw ApiException.conflict("VEHICLE_INACTIVE", "Xe đang ngừng hoạt động");
        if (v.getRegistrationExpiry() != null && v.getRegistrationExpiry().isBefore(day)) throw ApiException.conflict("REGISTRATION_EXPIRED", "Xe hết hạn đăng kiểm");
        String off = trips.offReason(d.getId(), v.getId(), day);
        if (off != null) throw ApiException.conflict("OFF_DAY", off);
        int minutes = (int) Math.round(r.getDistanceKm() / 50.0 * 60);
        List<String> c = trips.conflicts(d.getId(), r.getDepartureTime(), minutes, null);
        if (!c.isEmpty()) throw ApiException.conflict("TIME_CONFLICT", "Trùng giờ với " + String.join(", ", c));
        r.setDriver(d); r.setVehicle(v); r.setStatus(RideRequest.ACCEPTED); r.setAcceptedAt(Instant.now());
        try {
            requests.saveAndFlush(r);
        } catch (ObjectOptimisticLockingFailureException e) {
            throw ApiException.conflict("ALREADY_TAKEN", "Tài xế khác vừa nhận yêu cầu này");
        }
        return Dtos.view(r, true);
    }

    /** Tai xe cap nhat: PICKED_UP, COMPLETED, hoac tra lai (RELEASE) -> yeu cau mo lai cho tai xe khac. */
    @Transactional
    public RideRequestView driverUpdate(CurrentUser u, long id, String action) {
        Driver d = fleet.me(u);
        RideRequest r = req(id);
        if (r.getDriver() == null || !r.getDriver().getId().equals(d.getId())) throw ApiException.notFound("Yêu cầu");
        switch (action) {
            case "PICKED_UP" -> { expect(r, RideRequest.ACCEPTED); r.setStatus(RideRequest.PICKED_UP); }
            case "COMPLETED" -> { expect(r, RideRequest.PICKED_UP); r.setStatus(RideRequest.COMPLETED); }
            case "NO_SHOW" -> { expect(r, RideRequest.ACCEPTED); r.setStatus(RideRequest.CANCELLED); r.setCancelReason("CUSTOMER_NO_SHOW"); }
            case "RELEASE" -> {
                expect(r, RideRequest.ACCEPTED);
                r.setDriver(null); r.setVehicle(null); r.setAcceptedAt(null); r.setStatus(RideRequest.OPEN);
            }
            default -> throw ApiException.badRequest("INVALID_ACTION", "Thao tác không hợp lệ");
        }
        return Dtos.view(r, true);
    }

    private static void expect(RideRequest r, String status) {
        if (!status.equals(r.getStatus())) throw ApiException.conflict("INVALID_TRANSITION", "Trạng thái hiện tại: " + r.getStatus());
    }

    RideRequest req(long id) { return requests.findById(id).orElseThrow(() -> ApiException.notFound("Yêu cầu")); }

    Area area(long id) {
        Area a = areas.findById(id).orElseThrow(() -> ApiException.notFound("Khu vực"));
        if (!a.isActive()) throw ApiException.badRequest("AREA_INACTIVE", "Khu vực " + a.getName() + " tạm ngừng phục vụ");
        return a;
    }
}
