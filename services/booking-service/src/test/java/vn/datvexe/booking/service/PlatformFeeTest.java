package vn.datvexe.booking.service;

import org.junit.jupiter.api.Test;
import vn.datvexe.booking.client.TripClient;
import vn.datvexe.booking.domain.Booking;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class PlatformFeeTest {
    private static final TripClient.Quote QUOTE = new TripClient.Quote(1, 0, 4, 305, new BigDecimal("290000"),
            "SCHEDULED", Instant.now(), 1, new BigDecimal("6000"), new BigDecimal("296000"), new BigDecimal("0.08"));

    @Test
    void tach_tien_2_ghe_thanh_gia_ve_phi_dich_vu_hoa_hong_va_tien_tra_nha_xe() {
        Booking b = new Booking();
        BookingService.applyPricing(b, QUOTE, 2);
        assertThat(b.getTicketAmount()).isEqualByComparingTo("580000");
        assertThat(b.getServiceFee()).isEqualByComparingTo("12000");
        assertThat(b.getAmount()).isEqualByComparingTo("592000");       // khach tra
        assertThat(b.getCommissionAmount()).isEqualByComparingTo("46400"); // 8%
        assertThat(b.getOperatorPayout()).isEqualByComparingTo("533600");
        // bat bien: khach tra = tra nha xe + doanh thu nen tang
        assertThat(b.getOperatorPayout().add(b.getCommissionAmount()).add(b.getServiceFee())).isEqualByComparingTo(b.getAmount());
    }

    @Test
    void khach_tu_huy_chi_hoan_gia_ve_loi_he_thong_hoan_toan_bo() {
        Booking b = new Booking();
        BookingService.applyPricing(b, QUOTE, 1);
        b.setCancelReason("USER_CANCELLED");
        assertThat(SagaHandler.refundAmount(b)).isEqualByComparingTo("290000");
        b.setCancelReason("SEAT_LOST_AFTER_EXPIRY");
        assertThat(SagaHandler.refundAmount(b)).isEqualByComparingTo("296000");
    }
}
