package vn.datvexe.trip.service;

import org.junit.jupiter.api.Test;
import vn.datvexe.common.fleet.LicenseRules;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PricingServiceTest {
    private final PricingService pricing = new PricingService(new PricingProperties(
            new BigDecimal("1.30"), List.of(LocalDate.of(2027, 2, 5)), null, null, null, null, null));
    private static final LocalDate THUONG = LocalDate.of(2027, 3, 10);

    @Test
    void di_ghep_tinh_theo_ghe_cong_phu_thu_khu_vuc_mot_lan() {
        var p = pricing.price(new BigDecimal("150000"), new BigDecimal("1200000"), 3, false,
                new BigDecimal("150000"), BigDecimal.ZERO, THUONG);
        assertThat(p.ticketAmount()).isEqualByComparingTo("600000"); // 3 x 150k + 150k phu thu san bay
        assertThat(p.serviceFee()).isEqualByComparingTo("0");
    }

    @Test
    void bao_xe_khong_phu_thuoc_so_khach_va_le_tet_tang_gia() {
        var thuong = pricing.price(new BigDecimal("150000"), new BigDecimal("1200000"), 1, true, BigDecimal.ZERO, BigDecimal.ZERO, THUONG);
        var tet = pricing.price(new BigDecimal("150000"), new BigDecimal("1200000"), 1, true, BigDecimal.ZERO, BigDecimal.ZERO,
                LocalDate.of(2027, 2, 5));
        assertThat(thuong.ticketAmount()).isEqualByComparingTo("1200000");
        assertThat(tet.ticketAmount()).isEqualByComparingTo("1560000");
    }

    @Test
    void goi_y_gia_theo_yeu_cau_lam_tron_10_nghin() {
        assertThat(pricing.suggest(95, 1, false, THUONG)).isEqualByComparingTo("160000");   // 95 x 1.600 = 152k
        assertThat(pricing.suggest(95, 4, true, THUONG)).isEqualByComparingTo("1050000");   // 95 x 11.000
    }

    @Test
    void hang_gplx_phai_du_cho_so_khach() {
        assertThat(LicenseRules.check("B", LocalDate.of(2030, 1, 1), 6, THUONG)).isNull();
        assertThat(LicenseRules.check("B", LocalDate.of(2030, 1, 1), 9, THUONG)).contains("D1");
        assertThat(LicenseRules.check("D_OLD", LocalDate.of(2030, 1, 1), 15, THUONG)).isNull();
        assertThat(LicenseRules.check("D1", LocalDate.of(2026, 1, 1), 9, THUONG)).contains("hết hạn");
    }
}
