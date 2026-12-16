package vn.datvexe.trip.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import vn.datvexe.common.geo.GeoPoint;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Gia xe ghep:
 *   - Di ghep: gia 1 ghe (tai xe dat theo tuyen) x so khach.
 *   - Bao xe: gia ca xe (tai xe dat), khong phu thuoc so khach.
 *   + phu thu khu vuc don / tra (vd san bay), cong 1 lan cho ca don.
 *   x he so Le / Tet.
 * Lam tron len boi so 1.000d.
 * Phi nen tang: CHI TAI XE chiu (commissionRate cua tai xe, mac dinh 2% tien moi chuyen), tru vao tien tai xe nhan.
 * Khach KHONG tra phi dich vu: tong tien khach tra = dung tien xe (serviceFee luon = 0).
 */
@Service
@RequiredArgsConstructor
public class PricingService {
    private final PricingProperties props;

    public record Price(BigDecimal pricePerSeat, BigDecimal multiplier, List<String> reasons, BigDecimal surcharge,
                        BigDecimal ticketAmount, BigDecimal serviceFee) {}

    public Price price(BigDecimal seatPrice, BigDecimal wholeCarPrice, int seats, boolean wholeCar,
                       BigDecimal pickupSurcharge, BigDecimal dropoffSurcharge, LocalDate travelDate) {
        List<String> reasons = new ArrayList<>();
        BigDecimal m = BigDecimal.ONE;
        if (props.holidays().contains(travelDate)) {
            m = props.holidayMultiplier();
            reasons.add("Giá ngày Lễ/Tết x" + m.stripTrailingZeros().toPlainString());
        }
        BigDecimal perSeat = roundUpThousand(seatPrice.multiply(m));
        BigDecimal surcharge = roundUpThousand(pickupSurcharge.add(dropoffSurcharge).multiply(m));
        if (surcharge.signum() > 0) reasons.add("Phụ thu khu vực đón/trả");
        BigDecimal base = wholeCar ? roundUpThousand(wholeCarPrice.multiply(m)) : perSeat.multiply(BigDecimal.valueOf(seats));
        if (wholeCar) reasons.add("Bao trọn xe");
        BigDecimal ticket = base.add(surcharge);
        return new Price(perSeat, m, reasons, surcharge, ticket, BigDecimal.ZERO);
    }

    public BigDecimal multiplier(LocalDate d) { return props.holidays().contains(d) ? props.holidayMultiplier() : BigDecimal.ONE; }

    /** Quang duong duong bo uoc tinh = duong chim bay x 1.25 (duong o mien Bac kha quanh co quanh do thi). */
    public static double roadKm(GeoPoint a, GeoPoint b) { return Math.round(a.distanceKm(b) * 1.25 * 10) / 10.0; }

    /** Goi y gia cho chuyen theo yeu cau. Gia toi thieu = 80% goi y (khach duoc tang, khong duoc ha qua thap). */
    public BigDecimal suggest(double km, int passengers, boolean privateCar, LocalDate d) {
        BigDecimal kmB = BigDecimal.valueOf(Math.max(km, 10));
        BigDecimal p;
        if (privateCar) {
            BigDecimal rate = passengers <= 4 ? props.privatePerKm4() : passengers <= 6 ? props.privatePerKm7()
                    : passengers <= 9 ? props.privatePerKm9() : props.privatePerKm16();
            p = rate.multiply(kmB).max(new BigDecimal("250000"));
        } else {
            p = props.sharedPerKm().multiply(kmB).max(new BigDecimal("80000")).multiply(BigDecimal.valueOf(passengers));
        }
        return roundUp(p.multiply(multiplier(d)), 10000);
    }

    static BigDecimal roundUpThousand(BigDecimal v) { return roundUp(v, 1000); }

    static BigDecimal roundUp(BigDecimal v, int unit) {
        BigDecimal u = BigDecimal.valueOf(unit);
        return v.divide(u, 0, RoundingMode.CEILING).multiply(u);
    }
}
