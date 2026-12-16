package vn.datvexe.trip.service;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * @param holidayMultiplier he so gia ngay Le / Tet (tai xe xe ghep thuong tang 20-50%)
 * @param holidays          danh sach ngay Le / Tet
 * @param sharedPerKm       goi y gia DI GHEP theo yeu cau: dong / km / nguoi
 * @param privatePerKm4     goi y gia BAO XE den 4 khach: dong / km
 * @param privatePerKm7     ... den 6 khach (xe 7 cho)
 * @param privatePerKm9     ... den 9 khach (limousine)
 * @param privatePerKm16    ... tren 9 khach
 */
@ConfigurationProperties(prefix = "app.pricing")
public record PricingProperties(BigDecimal holidayMultiplier, List<LocalDate> holidays,
                                BigDecimal sharedPerKm, BigDecimal privatePerKm4, BigDecimal privatePerKm7,
                                BigDecimal privatePerKm9, BigDecimal privatePerKm16) {
    public PricingProperties {
        if (holidayMultiplier == null) holidayMultiplier = BigDecimal.ONE;
        if (holidays == null) holidays = List.of();
        if (sharedPerKm == null) sharedPerKm = new BigDecimal("1600");
        if (privatePerKm4 == null) privatePerKm4 = new BigDecimal("11000");
        if (privatePerKm7 == null) privatePerKm7 = new BigDecimal("13000");
        if (privatePerKm9 == null) privatePerKm9 = new BigDecimal("16000");
        if (privatePerKm16 == null) privatePerKm16 = new BigDecimal("20000");
    }
}
