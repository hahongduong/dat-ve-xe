package vn.datvexe.trip.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import vn.datvexe.common.event.Events;
import vn.datvexe.common.event.Topics;
import vn.datvexe.common.fleet.LicenseRules;
import vn.datvexe.common.web.ApiException;
import vn.datvexe.outbox.OutboxWriter;
import vn.datvexe.trip.api.Dtos;
import vn.datvexe.trip.api.Dtos.*;
import vn.datvexe.trip.domain.Model.*;
import vn.datvexe.trip.domain.Repositories.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.*;
import java.util.*;

import static vn.datvexe.trip.domain.Model.PICKUP_WINDOW_MIN;

/**
 * Vong doi chuyen xe ghep:
 *   ke hoach lap lai --(sinh tu dong 14 ngay toi)--> PLANNED (khach KHONG thay)
 *   tai xe vao app XAC NHAN CHAY --> OPEN (khach tim thay, dat cho) + su kien trip.created cho booking-service
 *   --> PICKING_UP (bat dau di don, ngung nhan khach) --> RUNNING --> COMPLETED
 *   bat ky luc nao truoc khi chay: CANCELLED (chuyen da mo ban -> trip.cancelled: huy ve, hoan tien)
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TripService {
    static final ZoneId VN = ZoneId.of("Asia/Ho_Chi_Minh");
    static final List<String> BUSY = List.of(Trip.PLANNED, Trip.OPEN, Trip.PICKING_UP, Trip.RUNNING);

    private final TripRepo trips;
    private final ScheduleRepo schedules;
    private final OffDayRepo offDays;
    private final RideRequestRepo requests;
    private final OutboxWriter outbox;
    private final TransactionTemplate tx;

    @Value("${app.trip-generation.days-ahead:14}") private int daysAhead;
    /** Chi duoc xac nhan chay truoc gio xuat phat toi da N ngay: tranh "chuyen ao" dat san qua xa. */
    @Value("${app.confirm.max-days-ahead:3}") private int confirmMaxDaysAhead;
    /** Phai xac nhan truoc gio xuat phat it nhat N phut de khach con kip dat. */
    @Value("${app.confirm.min-minutes-before:15}") private int confirmMinMinutesBefore;

    // ======================= sinh chuyen du kien =======================
    @EventListener(ApplicationReadyEvent.class)
    public void onStartup() { generateAll(); }

    @Scheduled(cron = "0 5 0 * * *", zone = "Asia/Ho_Chi_Minh")
    public void nightly() { generateAll(); }

    public void generateAll() {
        int created = 0;
        for (Schedule s : schedules.findByActiveTrue()) created += Objects.requireNonNull(tx.execute(st -> generateFor(s)));
        if (created > 0) log.info("Da sinh {} chuyen du kien cho {} ngay toi", created, daysAhead);
    }

    /** Sinh chuyen PLANNED cho 1 ke hoach (bo qua ngay nghi, ngay khong chay, gio trung chuyen khac). */
    @Transactional
    public int generateFor(Schedule s) {
        if (!s.isActive() || !s.getRoute().isActive()) return 0;
        LocalDate today = LocalDate.now(VN);
        int created = 0;
        for (int i = 0; i < daysAhead; i++) {
            LocalDate d = today.plusDays(i);
            if (!s.runsOn(d)) continue;
            Instant dep = d.atTime(s.getDepartureTime()).atZone(VN).toInstant();
            if (dep.isBefore(Instant.now()) || trips.existsByScheduleIdAndDepartureTime(s.getId(), dep)) continue;
            if (offReason(s.getDriverId(), s.getVehicle().getId(), d) != null) continue;
            if (!conflicts(s.getDriverId(), dep, s.getRoute().getDurationMinutes(), null).isEmpty()) continue;
            Trip t = new Trip();
            t.setDriver(driverRef(s)); t.setRoute(s.getRoute()); t.setVehicle(s.getVehicle());
            t.setScheduleId(s.getId()); t.setDepartureTime(dep); t.setSeatCount(s.getVehicle().getSeatCount());
            t.setSeatPrice(s.getRoute().getSeatPrice()); t.setWholeCarPrice(wholeCar(s.getRoute(), s.getVehicle()));
            t.setStatus(Trip.PLANNED);
            trips.save(t);
            created++;
        }
        return created;
    }

    @jakarta.persistence.PersistenceContext private jakarta.persistence.EntityManager em;

    /** Ke hoach chi luu driverId -> lay reference (khong query) de gan khoa ngoai cho chuyen. */
    private Driver driverRef(Schedule s) { return em.getReference(Driver.class, s.getDriverId()); }

    /** Gia bao xe: tuyen co gia rieng thi dung, khong thi = gia ghe x so ghe x 90%, lam tron 10.000d. */
    static BigDecimal wholeCar(Route r, Vehicle v) {
        if (r.getWholeCarPrice() != null) return r.getWholeCarPrice();
        return r.getSeatPrice().multiply(BigDecimal.valueOf(v.getSeatCount() * 0.9))
                .divide(BigDecimal.valueOf(10000), 0, RoundingMode.CEILING).multiply(BigDecimal.valueOf(10000));
    }

    /** Ly do khong chay duoc ngay d (tai xe nghi / xe nghi), null neu duoc. */
    public String offReason(Long driverId, Long vehicleId, LocalDate d) {
        for (OffDay o : offDays.on(driverId, d)) {
            if (o.getVehicleId() == null) return "Tài xế nghỉ" + (o.getReason() == null ? "" : ": " + o.getReason());
            if (o.getVehicleId().equals(vehicleId)) return "Xe nghỉ" + (o.getReason() == null ? "" : ": " + o.getReason());
        }
        return null;
    }

    /** Thoi gian toi thieu tai xe nghi / quay dau giua 2 chuyen (xe ghep thuc te ~30 phut). */
    static final int TURNAROUND_MIN = 30;

    /** Chuyen / yeu cau da nhan cua tai xe chong gio voi khoang [dep, dep + gio don + thoi gian chay + quay dau]. */
    public List<String> conflicts(Long driverId, Instant dep, int durationMin, Long ignoreTripId) {
        Instant from = dep.minus(Duration.ofHours(8)), to = dep.plus(Duration.ofMinutes(durationMin + TURNAROUND_MIN + PICKUP_WINDOW_MIN));
        List<String> out = new ArrayList<>();
        for (Trip t : trips.activeAround(driverId, BUSY, from, to)) {
            if (t.getId().equals(ignoreTripId)) continue;
            Instant busyFrom = t.getDepartureTime(), busyTo = t.arriveAt().plus(Duration.ofMinutes(TURNAROUND_MIN));
            Instant mineTo = dep.plus(Duration.ofMinutes(durationMin + TURNAROUND_MIN + PICKUP_WINDOW_MIN));
            if (dep.isBefore(busyTo) && busyFrom.isBefore(mineTo)) out.add("chuyến " + t.getRoute().name() + " lúc " + hhmm(t.getDepartureTime()));
        }
        for (RideRequest r : requests.forDriver(driverId, from, to)) {
            if (!RideRequest.ACCEPTED.equals(r.getStatus()) && !RideRequest.PICKED_UP.equals(r.getStatus())) continue;
            Instant busyTo = r.getDepartureTime().plus(Duration.ofMinutes((long) (r.getDistanceKm() * 1.5) + TURNAROUND_MIN));
            if (dep.isBefore(busyTo) && r.getDepartureTime().isBefore(dep.plus(Duration.ofMinutes(durationMin + PICKUP_WINDOW_MIN + TURNAROUND_MIN)))) {
                out.add("chuyến theo yêu cầu lúc " + hhmm(r.getDepartureTime()));
            }
        }
        return out;
    }

    static String hhmm(Instant i) { return LocalTime.ofInstant(i, VN).withSecond(0).withNano(0).toString() + " " + LocalDate.ofInstant(i, VN); }

    // ======================= thao tac cua tai xe =======================
    public List<PlanDay> plan(Driver d, LocalDate from, LocalDate to, List<Vehicle> myVehicles) {
        if (to.isBefore(from) || from.plusDays(62).isBefore(to)) throw ApiException.badRequest("INVALID_RANGE", "Khoảng ngày tối đa 62 ngày");
        Instant a = from.atStartOfDay(VN).toInstant(), b = to.plusDays(1).atStartOfDay(VN).toInstant();
        List<Trip> all = trips.forDriver(d.getId(), a, b);
        List<RideRequest> reqs = requests.forDriver(d.getId(), a, b);
        List<PlanDay> out = new ArrayList<>();
        for (LocalDate day = from; !day.isAfter(to); day = day.plusDays(1)) {
            LocalDate dd = day;
            List<OffDay> off = offDays.on(d.getId(), day);
            OffDay driverOff = off.stream().filter(o -> o.getVehicleId() == null).findFirst().orElse(null);
            List<String> vehiclesOff = off.stream().filter(o -> o.getVehicleId() != null)
                    .map(o -> myVehicles.stream().filter(v -> v.getId().equals(o.getVehicleId())).map(Vehicle::getPlate).findFirst().orElse("#" + o.getVehicleId()))
                    .toList();
            out.add(new PlanDay(day, driverOff != null, driverOff == null ? null : driverOff.getReason(), vehiclesOff,
                    all.stream().filter(t -> LocalDate.ofInstant(t.getDepartureTime(), VN).equals(dd)).map(Dtos::view).toList(),
                    reqs.stream().filter(r -> LocalDate.ofInstant(r.getDepartureTime(), VN).equals(dd)).map(r -> Dtos.view(r, true)).toList()));
        }
        return out;
    }

    /** Chuyen dang le (tang cuong, chuyen ve muon...). confirmNow = mo ban luon. */
    @Transactional
    public TripView createAdHoc(Driver d, Route r, Vehicle v, AdHocTripInput in) {
        if (in.departureTime().isBefore(Instant.now().plus(Duration.ofMinutes(confirmMinMinutesBefore)))) {
            throw ApiException.badRequest("INVALID_TIME", "Giờ xuất phát phải sau thời điểm hiện tại ít nhất " + confirmMinMinutesBefore + " phút");
        }
        if (in.departureTime().isAfter(Instant.now().plus(Duration.ofDays(30)))) {
            throw ApiException.badRequest("INVALID_TIME", "Chỉ tạo chuyến trong vòng 30 ngày tới");
        }
        LocalDate day = LocalDate.ofInstant(in.departureTime(), VN);
        String off = offReason(d.getId(), v.getId(), day);
        if (off != null) throw ApiException.conflict("OFF_DAY", off + " ngày " + day);
        List<String> c = conflicts(d.getId(), in.departureTime(), r.getDurationMinutes(), null);
        if (!c.isEmpty()) throw ApiException.conflict("TIME_CONFLICT", "Trùng giờ với " + String.join(", ", c));
        Trip t = new Trip();
        t.setDriver(d); t.setRoute(r); t.setVehicle(v);
        t.setDepartureTime(in.departureTime()); t.setSeatCount(v.getSeatCount());
        t.setSeatPrice(in.seatPrice() != null ? in.seatPrice() : r.getSeatPrice());
        t.setWholeCarPrice(in.wholeCarPrice() != null ? in.wholeCarPrice() : wholeCar(r, v));
        t.setNote(in.note());
        t.setStatus(Trip.PLANNED);
        trips.save(t);
        if (in.confirmNow()) confirm(d, t);
        return Dtos.view(t);
    }

    /** Sua chuyen chua mo ban: doi xe / gia / ghi chu. Chuyen da mo ban chi sua ghi chu (gia da bao khach). */
    @Transactional
    public TripView update(Driver d, Trip t, Vehicle newVehicle, TripUpdate in) {
        if (in.note() != null) t.setNote(in.note());
        boolean planned = Trip.PLANNED.equals(t.getStatus());
        if (!planned && (newVehicle != null || in.seatPrice() != null || in.wholeCarPrice() != null)) {
            throw ApiException.conflict("TRIP_ALREADY_OPEN", "Chuyến đã mở bán: chỉ sửa được ghi chú. Hủy chuyến nếu cần đổi xe.");
        }
        if (newVehicle != null) {
            String off = offReason(d.getId(), newVehicle.getId(), LocalDate.ofInstant(t.getDepartureTime(), VN));
            if (off != null) throw ApiException.conflict("OFF_DAY", off);
            t.setVehicle(newVehicle);
            t.setSeatCount(newVehicle.getSeatCount());
            if (in.wholeCarPrice() == null) t.setWholeCarPrice(wholeCar(t.getRoute(), newVehicle));
        }
        if (in.seatPrice() != null) t.setSeatPrice(in.seatPrice());
        if (in.wholeCarPrice() != null) t.setWholeCarPrice(in.wholeCarPrice());
        return Dtos.view(t);
    }

    /**
     * XAC NHAN CHAY: tu luc nay khach moi tim thay chuyen. Kiem tra lai moi dieu kien vi ke hoach co the da lap tu lau:
     * tai xe da duoc duyet, GPLX con han va du hang cho xe, xe con dang kiem / bao hiem, khong nghi, khong trung gio.
     */
    @Transactional
    public TripView confirm(Driver d, Trip t) {
        if (!Trip.PLANNED.equals(t.getStatus())) {
            if (Trip.OPEN.equals(t.getStatus())) return Dtos.view(t); // bam 2 lan
            throw ApiException.conflict("TRIP_NOT_PLANNED", "Chỉ xác nhận được chuyến dự kiến");
        }
        if (!Driver.ACTIVE.equals(d.getStatus())) {
            throw ApiException.forbidden(Driver.PENDING.equals(d.getStatus())
                    ? "Hồ sơ tài xế đang chờ quản trị viên duyệt GPLX, chưa thể nhận khách" : "Tài khoản tài xế đang bị khóa");
        }
        Instant now = Instant.now();
        if (t.getDepartureTime().isBefore(now.plus(Duration.ofMinutes(confirmMinMinutesBefore)))) {
            throw ApiException.conflict("TOO_LATE", "Đã quá giờ xác nhận (cần trước giờ xuất phát " + confirmMinMinutesBefore + " phút)");
        }
        if (t.getDepartureTime().isAfter(now.plus(Duration.ofDays(confirmMaxDaysAhead)))) {
            throw ApiException.conflict("TOO_EARLY", "Chỉ xác nhận chạy trong vòng " + confirmMaxDaysAhead + " ngày trước giờ xuất phát");
        }
        LocalDate day = LocalDate.ofInstant(t.getDepartureTime(), VN);
        Vehicle v = t.getVehicle();
        String issue = LicenseRules.check(d.getLicenseClass(), d.getLicenseExpiry(), v.getSeatCount(), day);
        if (issue != null) throw ApiException.conflict("LICENSE_NOT_MATCH", issue);
        if (!"ACTIVE".equals(v.getStatus())) throw ApiException.conflict("VEHICLE_INACTIVE", "Xe " + v.getPlate() + " đang ngừng hoạt động / bảo dưỡng");
        if (v.getRegistrationExpiry() != null && v.getRegistrationExpiry().isBefore(day)) throw ApiException.conflict("REGISTRATION_EXPIRED", "Xe hết hạn đăng kiểm trước ngày chạy");
        if (v.getInsuranceExpiry() != null && v.getInsuranceExpiry().isBefore(day)) throw ApiException.conflict("INSURANCE_EXPIRED", "Xe hết hạn bảo hiểm trước ngày chạy");
        String off = offReason(d.getId(), v.getId(), day);
        if (off != null) throw ApiException.conflict("OFF_DAY", off);
        List<String> c = conflicts(d.getId(), t.getDepartureTime(), t.getRoute().getDurationMinutes(), t.getId());
        if (!c.isEmpty()) throw ApiException.conflict("TIME_CONFLICT", "Trùng giờ với " + String.join(", ", c));

        t.setStatus(Trip.OPEN);
        t.setConfirmedAt(now);
        // booking-service tao kho ghe (cung transaction nho outbox)
        outbox.append(Topics.TRIP_CREATED, t.getId(), new Events.TripCreated(Events.newId(), now, t.getId(), t.getRoute().getId(),
                d.getId(), t.getSeatCount(), 2, t.getDepartureTime()));
        return Dtos.view(t);
    }

    /** Chuyen trang thai van hanh: PICKING_UP (dang don) -> RUNNING -> COMPLETED. */
    @Transactional
    public TripView advance(Trip t, String to) {
        String from = t.getStatus();
        boolean ok = switch (to) {
            case Trip.PICKING_UP -> Trip.OPEN.equals(from);
            case Trip.RUNNING -> Trip.PICKING_UP.equals(from) || Trip.OPEN.equals(from);
            case Trip.COMPLETED -> Trip.RUNNING.equals(from);
            case Trip.OPEN -> Trip.PICKING_UP.equals(from); // mo lai nhan khach (vd con cho trong)
            default -> false;
        };
        if (!ok) throw ApiException.conflict("INVALID_TRANSITION", "Không thể chuyển từ " + from + " sang " + to);
        if (Trip.PICKING_UP.equals(to) && t.getDepartureTime().isAfter(Instant.now().plus(Duration.ofHours(2)))) {
            throw ApiException.conflict("TOO_EARLY", "Chỉ bắt đầu đón khách trong vòng 2 giờ trước giờ xuất phát");
        }
        t.setStatus(to);
        return Dtos.view(t);
    }

    @Transactional
    public TripView cancel(Trip t, String reason) {
        if (Trip.CANCELLED.equals(t.getStatus())) return Dtos.view(t);
        if (Trip.RUNNING.equals(t.getStatus()) || Trip.COMPLETED.equals(t.getStatus())) {
            throw ApiException.conflict("TRIP_NOT_CANCELLABLE", "Chuyến đã chạy, không hủy được");
        }
        boolean opened = !Trip.PLANNED.equals(t.getStatus());
        t.setStatus(Trip.CANCELLED);
        t.setNote(reason == null ? t.getNote() : reason);
        if (opened) {
            outbox.append(Topics.TRIP_CANCELLED, t.getId(), new Events.TripCancelled(Events.newId(), Instant.now(), t.getId(),
                    t.getDriver().getId(), "TRIP_CANCELLED"));
        }
        return Dtos.view(t);
    }

    @Transactional
    public void removePlannedOf(long scheduleId) {
        Instant now = Instant.now();
        trips.findAll().stream()
                .filter(t -> Objects.equals(t.getScheduleId(), scheduleId) && Trip.PLANNED.equals(t.getStatus()) && t.getDepartureTime().isAfter(now))
                .forEach(t -> t.setStatus(Trip.CANCELLED));
    }

    /** Ngay nghi moi: chuyen du kien bi bo, chuyen da mo ban bi huy (hoan tien cho khach). @return [so du kien bo, so da mo bi huy] */
    @Transactional
    public int[] applyOffDay(Driver d, OffDay o) {
        Instant a = o.getFromDate().atStartOfDay(VN).toInstant(), b = o.getToDate().plusDays(1).atStartOfDay(VN).toInstant();
        int removed = 0, cancelled = 0;
        for (Trip t : trips.forDriver(d.getId(), a, b)) {
            if (o.getVehicleId() != null && !o.getVehicleId().equals(t.getVehicle().getId())) continue;
            if (Trip.PLANNED.equals(t.getStatus())) { t.setStatus(Trip.CANCELLED); t.setNote("Nghỉ: " + Objects.toString(o.getReason(), "")); removed++; }
            else if (Trip.OPEN.equals(t.getStatus())) { cancel(t, "Tài xế nghỉ: " + Objects.toString(o.getReason(), "")); cancelled++; }
        }
        return new int[]{removed, cancelled};
    }

    // ======================= don dep dinh ky =======================
    /** Chuyen du kien qua gio ma khong xac nhan -> huy; chuyen da chay qua gio den 6 tieng -> hoan thanh. */
    @Scheduled(fixedDelay = 300_000, initialDelay = 60_000)
    @Transactional
    public void housekeeping() {
        Instant now = Instant.now();
        for (Trip t : trips.inRange(now.minus(Duration.ofDays(3)), now, null)) {
            if (Trip.PLANNED.equals(t.getStatus())) { t.setStatus(Trip.CANCELLED); t.setNote("Tài xế không xác nhận chạy"); }
            else if (!Trip.CANCELLED.equals(t.getStatus()) && !Trip.COMPLETED.equals(t.getStatus())
                    && t.arriveAt().plus(Duration.ofHours(6)).isBefore(now)) t.setStatus(Trip.COMPLETED);
        }
        for (RideRequest r : requests.expired(now)) { r.setStatus(RideRequest.EXPIRED); }
    }
}
