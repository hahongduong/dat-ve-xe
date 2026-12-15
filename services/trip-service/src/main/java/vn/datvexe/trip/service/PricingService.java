package vn.datvexe.trip.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import vn.datvexe.trip.domain.Route;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Gia dong theo chang:
 *   gia = pricePerKm * so km (tu diem len toi diem xuong) * he so ngay
 *   he so ngay = le/Tet (1.3) uu tien hon cuoi tuan T6-CN (1.1)
 * Lam tron len boi so 1.000d (thoi quen gia ve o VN).
 *
 * PHI NEN TANG (mo hinh san):
 *   - Phi dich vu (khach tra them): max(serviceFeeMin, gia ve * serviceFeeRate), cong vao tong tien.
 *   - Hoa hong (nha xe tra): gia ve * commissionRate cua nha xe, tru vao tien doi soat cho nha xe.
 *   Doanh thu nen tang = phi dich vu + hoa hong.
 */
@Service
@RequiredArgsConstructor
public class PricingService {
    private final PricingProperties props;

    public record Quote(BigDecimal basePrice, BigDecimal multiplier, BigDecimal pricePerSeat, double km, List<String> reasons,
                        BigDecimal serviceFeePerSeat, BigDecimal totalPerSeat, BigDecimal commissionRate) {}

    public Quote quote(Route route, int fromStop, int toStop, LocalDate travelDate, BigDecimal commissionRate) {
        if (fromStop >= toStop) throw new IllegalArgumentException("Diem xuong phai sau diem len");
        double km = route.stopAt(toStop).getKmFromStart() - route.stopAt(fromStop).getKmFromStart();
        BigDecimal base = route.getPricePerKm().multiply(BigDecimal.valueOf(km));
        List<String> reasons = new ArrayList<>();
        BigDecimal m = BigDecimal.ONE;
        if (props.holidays().contains(travelDate)) {
            m = props.holidayMultiplier();
            reasons.add("Le/Tet x" + m);
        } else if (isWeekend(travelDate)) {
            m = props.weekendMultiplier();
            reasons.add("Cuoi tuan x" + m);
        }
        BigDecimal price = roundUpThousand(base.multiply(m));
        BigDecimal fee = roundUpThousand(price.multiply(props.serviceFeeRate()).max(props.serviceFeeMin()));
        return new Quote(roundUpThousand(base), m, price, km, reasons, fee, price.add(fee),
                commissionRate == null ? BigDecimal.ZERO : commissionRate);
    }

    static boolean isWeekend(LocalDate d) {
        DayOfWeek w = d.getDayOfWeek();
        return w == DayOfWeek.FRIDAY || w == DayOfWeek.SATURDAY || w == DayOfWeek.SUNDAY;
    }

    static BigDecimal roundUpThousand(BigDecimal v) {
        return v.divide(BigDecimal.valueOf(1000), 0, RoundingMode.CEILING).multiply(BigDecimal.valueOf(1000));
    }
}
