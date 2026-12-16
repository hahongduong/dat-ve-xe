package vn.datvexe.booking.service;

import org.junit.jupiter.api.Test;
import vn.datvexe.booking.client.TripClient;
import vn.datvexe.booking.domain.Booking;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PlatformFeeTest {
    /** 2 ghe x 150.000 + phu thu don san bay 100.000 = 400.000. Phi san 2% chi tai xe chiu, khach tra dung tien xe. */
    private static final TripClient.Quote QUOTE = new TripClient.Quote(1000, 0, 1, 95, new BigDecimal("150000"), BigDecimal.ONE,
            new BigDecimal("200000"), List.of(), "OPEN", Instant.now(), 100, BigDecimal.ZERO, new BigDecimal("200000"),
            new BigDecimal("0.02"), 2, false, new BigDecimal("100000"), new BigDecimal("400000"), BigDecimal.ZERO, 9,
            "Hà Nội → Ninh Bình", 8, "Sân bay Nội Bài", 20, "TP Ninh Bình");

    @Test
    void tach_tien_xe_hoa_hong_va_tai_xe_thuc_nhan() {
        Booking b = new Booking();
        BookingService.applyPricing(b, QUOTE);
        assertThat(b.getTicketAmount()).isEqualByComparingTo("400000");
        assertThat(b.getSurcharge()).isEqualByComparingTo("100000");
        assertThat(b.getAmount()).isEqualByComparingTo("400000");
        assertThat(b.getCommissionAmount()).isEqualByComparingTo("8000");
        assertThat(b.getServiceFee()).isEqualByComparingTo("0");
        assertThat(b.getOperatorPayout()).isEqualByComparingTo("392000");
        assertThat(b.getOperatorPayout().add(b.getCommissionAmount()).add(b.getServiceFee())).isEqualByComparingTo(b.getAmount());
        assertThat(b.getOperatorId()).isEqualTo(100L);
    }

    @Test
    void khach_tu_huy_hoan_tien_xe_loi_he_thong_hoan_toan_bo() {
        Booking b = new Booking();
        BookingService.applyPricing(b, QUOTE);
        b.setCancelReason("USER_CANCELLED");
        assertThat(SagaHandler.refundAmount(b)).isEqualByComparingTo("400000");
        b.setCancelReason("SEAT_LOST_AFTER_EXPIRY");
        assertThat(SagaHandler.refundAmount(b)).isEqualByComparingTo("400000");
    }
}
