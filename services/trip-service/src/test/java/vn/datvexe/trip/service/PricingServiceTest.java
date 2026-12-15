package vn.datvexe.trip.service;

import org.junit.jupiter.api.Test;
import vn.datvexe.trip.domain.Route;
import vn.datvexe.trip.domain.RouteStop;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PricingServiceTest {
    private final PricingService pricing = new PricingService(new PricingProperties(
            new BigDecimal("1.10"), new BigDecimal("1.30"), List.of(LocalDate.of(2027, 2, 5)),
            new BigDecimal("0.02"), new BigDecimal("5000")));

    private static final BigDecimal RATE = new BigDecimal("0.08");

    private static Route route() {
        Route r = new Route();
        r.setPricePerKm(new BigDecimal("950"));
        double[] km = {0, 55, 185, 275, 305};
        for (int i = 0; i < km.length; i++) {
            RouteStop s = new RouteStop();
            s.setStopOrder(i);
            s.setKmFromStart(km[i]);
            r.getStops().add(s);
        }
        return r;
    }

    @Test
    void ngay_thuong_tinh_theo_km_cua_chang_va_lam_tron_nghin() {
        var q = pricing.quote(route(), 1, 2, LocalDate.of(2027, 3, 10), RATE); // thu 4
        assertThat(q.km()).isEqualTo(130);
        assertThat(q.pricePerSeat()).isEqualByComparingTo("124000"); // 123.500 -> 124.000
    }

    @Test
    void cuoi_tuan_va_le_tet_co_he_so_rieng_le_uu_tien_hon() {
        assertThat(pricing.quote(route(), 0, 4, LocalDate.of(2027, 3, 13), RATE).multiplier()).isEqualByComparingTo("1.10");
        assertThat(pricing.quote(route(), 0, 4, LocalDate.of(2027, 2, 5), RATE).multiplier()).isEqualByComparingTo("1.30");
    }

    @Test
    void phi_dich_vu_2_phan_tram_toi_thieu_5000_va_cong_vao_tong() {
        var ngan = pricing.quote(route(), 1, 2, LocalDate.of(2027, 3, 10), RATE); // 124.000 x 2% = 2.480 -> min 5.000
        assertThat(ngan.serviceFeePerSeat()).isEqualByComparingTo("5000");
        assertThat(ngan.totalPerSeat()).isEqualByComparingTo("129000");
        var dai = pricing.quote(route(), 0, 4, LocalDate.of(2027, 3, 10), RATE); // 290.000 x 2% = 5.800 -> 6.000
        assertThat(dai.serviceFeePerSeat()).isEqualByComparingTo("6000");
        assertThat(dai.commissionRate()).isEqualByComparingTo("0.08");
    }

    @Test
    void chang_nguoc_bi_tu_choi() {
        assertThatThrownBy(() -> pricing.quote(route(), 3, 1, LocalDate.of(2027, 3, 10), RATE))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
