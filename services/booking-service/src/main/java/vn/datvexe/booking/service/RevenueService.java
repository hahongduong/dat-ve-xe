package vn.datvexe.booking.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import vn.datvexe.booking.domain.Repositories.BookingRepo;
import vn.datvexe.common.security.Roles;
import vn.datvexe.common.web.ApiException;
import vn.datvexe.common.web.CurrentUser;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

/**
 * Bao cao doi soat: nen tang thu ho tien ve, giu lai phi dich vu + hoa hong, tra phan con lai cho nha xe.
 * Nhan vien nha xe chi xem duoc so lieu nha xe minh; ADMIN xem toan san.
 */
@Service
@RequiredArgsConstructor
public class RevenueService {
    private static final ZoneId VN = ZoneId.of("Asia/Ho_Chi_Minh");
    private final BookingRepo bookings;

    public record OperatorRevenue(long operatorId, long tickets, BigDecimal ticketRevenue, BigDecimal serviceFees,
                                  BigDecimal commission, BigDecimal operatorPayout, BigDecimal retainedFeesFromCancellations,
                                  BigDecimal platformRevenue) {}

    public record RevenueReport(LocalDate from, LocalDate to, List<OperatorRevenue> operators,
                                BigDecimal totalPlatformRevenue, BigDecimal totalOperatorPayout) {}

    public RevenueReport report(CurrentUser user, LocalDate from, LocalDate to) {
        user.require(Roles.OPERATOR, Roles.ADMIN);
        if (to.isBefore(from)) throw ApiException.badRequest("INVALID_RANGE", "Ngay ket thuc truoc ngay bat dau");
        Long scope = user.has(Roles.ADMIN) ? null : user.operatorId();
        if (scope == null && !user.has(Roles.ADMIN)) throw ApiException.forbidden("Tai khoan chua gan nha xe");
        Instant a = from.atStartOfDay(VN).toInstant(), b = to.plusDays(1).atStartOfDay(VN).toInstant();

        List<OperatorRevenue> rows = bookings.revenue(a, b, scope).stream().map(r -> {
            BigDecimal fee = dec(r[3]), commission = dec(r[4]), retained = dec(r[6]);
            return new OperatorRevenue(((Number) r[0]).longValue(), ((Number) r[1]).longValue(), dec(r[2]), fee,
                    commission, dec(r[5]), retained, fee.add(commission).add(retained));
        }).toList();
        return new RevenueReport(from, to, rows,
                rows.stream().map(OperatorRevenue::platformRevenue).reduce(BigDecimal.ZERO, BigDecimal::add),
                rows.stream().map(OperatorRevenue::operatorPayout).reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    private static BigDecimal dec(Object o) { return o == null ? BigDecimal.ZERO : new BigDecimal(o.toString()); }
}
