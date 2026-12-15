package vn.datvexe.trip.service;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * @param serviceFeeRate phi dich vu nen tang khach tra, tinh tren gia ve moi ghe (0.02 = 2%)
 * @param serviceFeeMin  phi dich vu toi thieu moi ghe (VND)
 */
@ConfigurationProperties(prefix = "app.pricing")
public record PricingProperties(BigDecimal weekendMultiplier, BigDecimal holidayMultiplier, List<LocalDate> holidays,
                                BigDecimal serviceFeeRate, BigDecimal serviceFeeMin) {
    public PricingProperties {
        if (weekendMultiplier == null) weekendMultiplier = BigDecimal.ONE;
        if (holidayMultiplier == null) holidayMultiplier = BigDecimal.ONE;
        if (holidays == null) holidays = List.of();
        if (serviceFeeRate == null) serviceFeeRate = BigDecimal.ZERO;
        if (serviceFeeMin == null) serviceFeeMin = BigDecimal.ZERO;
    }
}
