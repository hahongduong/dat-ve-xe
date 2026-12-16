package vn.datvexe.booking.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import vn.datvexe.booking.domain.Booking;
import vn.datvexe.booking.domain.BookingStatus;
import vn.datvexe.booking.domain.Repositories.BookingRepo;
import vn.datvexe.common.export.Xlsx;
import vn.datvexe.common.security.Roles;
import vn.datvexe.common.web.ApiException;
import vn.datvexe.common.web.CurrentUser;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Thu nhap tai xe / doanh thu san theo NGAY CHAY.
 *  - Tien mat: tai xe cam tien cua khach, cuoi ky nop lai hoa hong cho san.
 *  - Online: san thu ho, cuoi ky tra tai xe (tien xe - hoa hong).
 * So du doi soat = (online tai xe duoc nhan) - (hoa hong tren ve tien mat): duong = san tra tai xe, am = tai xe nop san.
 * Tai xe chi xem so lieu cua minh; ADMIN xem toan san.
 */
@Service
@RequiredArgsConstructor
public class RevenueService {
    private static final ZoneId VN = ZoneId.of("Asia/Ho_Chi_Minh");
    private final BookingRepo bookings;

    public record DriverRevenue(long driverId, long bookings, long passengers, long noShows, BigDecimal gross, BigDecimal cash,
                                BigDecimal online, BigDecimal commission, BigDecimal driverNet, BigDecimal settlement) {}

    public record DayRevenue(LocalDate date, long bookings, long passengers, BigDecimal gross, BigDecimal driverNet) {}

    public record RevenueReport(LocalDate from, LocalDate to, List<DriverRevenue> drivers, List<DayRevenue> days,
                                BigDecimal totalGross, BigDecimal totalCommission, BigDecimal totalDriverNet) {}

    public RevenueReport report(CurrentUser user, LocalDate from, LocalDate to) {
        List<Booking> list = load(user, from, to);
        Map<Long, List<Booking>> byDriver = list.stream().collect(Collectors.groupingBy(Booking::getOperatorId, TreeMap::new, Collectors.toList()));
        List<DriverRevenue> drivers = byDriver.entrySet().stream().map(e -> summarize(e.getKey(), e.getValue())).toList();
        Map<LocalDate, List<Booking>> byDay = list.stream().collect(Collectors.groupingBy(b -> LocalDate.ofInstant(b.getDepartureTime(), VN), TreeMap::new, Collectors.toList()));
        List<DayRevenue> days = byDay.entrySet().stream().map(e -> new DayRevenue(e.getKey(), e.getValue().size(),
                e.getValue().stream().mapToLong(Booking::getPassengers).sum(), sum(e.getValue(), Booking::getTicketAmount),
                sum(e.getValue(), Booking::getOperatorPayout))).toList();
        return new RevenueReport(from, to, drivers, days, sum(list, Booking::getTicketAmount), sum(list, Booking::getCommissionAmount),
                sum(list, Booking::getOperatorPayout));
    }

    public byte[] export(CurrentUser user, LocalDate from, LocalDate to) {
        RevenueReport r = report(user, from, to);
        List<Booking> list = load(user, from, to);
        String sub = "Từ " + from + " đến " + to + (user.has(Roles.ADMIN) ? " · Toàn sàn" : "");
        try (Xlsx x = new Xlsx()) {
            x.sheet("Theo ngày", "DOANH THU THEO NGÀY CHẠY", sub, List.of("Ngày", "Số vé", "Số khách", "Tiền xe (đ)", "Tài xế thực nhận (đ)"),
                    r.days().stream().map(d -> List.<Object>of(d.date(), d.bookings(), d.passengers(), d.gross(), d.driverNet())).toList(),
                    new boolean[]{false, true, true, true, true});
            x.sheet("Đối soát", "ĐỐI SOÁT TÀI XẾ", sub + " · Số dư dương: sàn trả tài xế; âm: tài xế nộp sàn",
                    List.of("Mã tài xế", "Số vé", "Số khách", "Khách không đến", "Tiền xe (đ)", "Tiền mặt (đ)", "Online (đ)", "Phí sàn 2% (đ)", "Thực nhận (đ)", "Số dư đối soát (đ)"),
                    r.drivers().stream().map(d -> List.<Object>of(d.driverId(), d.bookings(), d.passengers(), d.noShows(), d.gross(), d.cash(),
                            d.online(), d.commission(), d.driverNet(), d.settlement())).toList(),
                    new boolean[]{false, true, true, true, true, true, true, true, true, true});
            x.sheet("Chi tiết vé", "CHI TIẾT VÉ", sub,
                    List.of("Mã vé", "Giờ chạy", "Tuyến", "Khách", "SĐT", "Số khách", "Bao xe", "Thanh toán", "Tiền xe (đ)", "Phí sàn 2% (đ)", "Thực nhận (đ)", "Trạng thái đón"),
                    list.stream().map(b -> Arrays.<Object>asList(b.getTicketCode(), b.getDepartureTime(), b.getRouteName(), b.getContactName(), b.getContactPhone(),
                            b.getPassengers(), b.isWholeCar() ? "Có" : "", b.isCash() ? "Tiền mặt" : "Online", b.getTicketAmount(),
                            b.getCommissionAmount(), b.getOperatorPayout(), vn.datvexe.booking.api.TripPassengerController.RIDE.getOrDefault(b.getRideStatus(), b.getRideStatus()))).toList(),
                    new boolean[]{false, false, false, false, false, true, false, false, true, true, true, false});
            return x.bytes();
        } catch (IOException e) { throw new IllegalStateException(e); }
    }

    private List<Booking> load(CurrentUser user, LocalDate from, LocalDate to) {
        user.require(Roles.DRIVER, Roles.ADMIN);
        if (to.isBefore(from) || from.plusDays(366).isBefore(to)) throw ApiException.badRequest("INVALID_RANGE", "Khoảng ngày không hợp lệ (tối đa 1 năm)");
        Long scope = user.has(Roles.ADMIN) ? null : user.operatorId();
        if (scope == null && !user.has(Roles.ADMIN)) throw ApiException.forbidden("Tài khoản chưa có hồ sơ tài xế");
        Instant a = from.atStartOfDay(VN).toInstant(), b = to.plusDays(1).atStartOfDay(VN).toInstant();
        return bookings.inRange(a, b, scope).stream().filter(x -> x.getStatus() == BookingStatus.CONFIRMED).toList();
    }

    private static DriverRevenue summarize(long driverId, List<Booking> l) {
        BigDecimal cash = sum(l.stream().filter(Booking::isCash).toList(), Booking::getTicketAmount);
        BigDecimal online = sum(l.stream().filter(b -> !b.isCash()).toList(), Booking::getTicketAmount);
        BigDecimal cashCommission = sum(l.stream().filter(Booking::isCash).toList(), Booking::getCommissionAmount);
        BigDecimal onlinePayout = sum(l.stream().filter(b -> !b.isCash()).toList(), Booking::getOperatorPayout);
        return new DriverRevenue(driverId, l.size(), l.stream().mapToLong(Booking::getPassengers).sum(),
                l.stream().filter(b -> Booking.NO_SHOW.equals(b.getRideStatus())).count(),
                cash.add(online), cash, online, sum(l, Booking::getCommissionAmount), sum(l, Booking::getOperatorPayout),
                onlinePayout.subtract(cashCommission));
    }

    private static BigDecimal sum(List<Booking> l, java.util.function.Function<Booking, BigDecimal> f) {
        return l.stream().map(f).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
