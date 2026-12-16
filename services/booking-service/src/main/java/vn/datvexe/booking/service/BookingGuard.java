package vn.datvexe.booking.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import vn.datvexe.booking.domain.Booking;
import vn.datvexe.booking.domain.BookingStatus;
import vn.datvexe.booking.domain.Repositories.BookingRepo;
import vn.datvexe.common.web.ApiException;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * CHONG DAT VE AO. Gateway da gioi han toc do theo IP (token bucket tren Redis); lop nay chan theo nghiep vu:
 *  1. Moi IP toi da N don / gio  -> 1 may tao nhieu tai khoan ao de giu cho.
 *  2. Moi tai khoan toi da M don dang hieu luc (chua di) -> 1 nguoi giu cho tren qua nhieu chuyen.
 *  3. Moi tai khoan chi 1 don dang hieu luc tren 1 chuyen -> muon them nguoi thi huy dat lai.
 *  4. Huy qua nhieu trong 7 ngay -> tam khoa dat cho.
 *  5. Bo chuyen (NO_SHOW) >= 2 lan trong 60 ngay -> chi duoc thanh toan online (khong dat "tra tien mat" roi bo).
 * Dem tu MySQL (nguon su that), co index (client_ip, created_at) va (user_id, created_at).
 */
@Component
@RequiredArgsConstructor
public class BookingGuard {
    static final List<BookingStatus> LIVE = List.of(BookingStatus.PENDING_PAYMENT, BookingStatus.CONFIRMED);

    private final BookingRepo bookings;

    @Value("${app.anti-spam.max-bookings-per-ip-per-hour:8}") private int maxPerIp;
    @Value("${app.anti-spam.max-active-bookings-per-user:3}") private int maxActive;
    @Value("${app.anti-spam.max-cancels-per-week:4}") private int maxCancels;
    @Value("${app.anti-spam.no-show-limit:2}") private int noShowLimit;

    public void check(long userId, String ip, long tripId, String paymentMethod) {
        Instant now = Instant.now();
        if (ip != null && bookings.countByClientIpAndCreatedAtAfter(ip, now.minus(Duration.ofHours(1))) >= maxPerIp) {
            throw new ApiException(429, "IP_RATE_LIMIT",
                    "Có quá nhiều lượt đặt chỗ từ mạng của bạn trong 1 giờ qua. Vui lòng thử lại sau.");
        }
        if (bookings.countByUserIdAndTripIdAndStatusIn(userId, tripId, LIVE) > 0) {
            throw ApiException.conflict("ALREADY_BOOKED", "Bạn đã có chỗ trên chuyến này. Muốn đổi số người, hãy hủy chỗ cũ rồi đặt lại.");
        }
        if (bookings.countByUserIdAndStatusInAndDepartureTimeAfter(userId, LIVE, now) >= maxActive) {
            throw ApiException.conflict("TOO_MANY_ACTIVE", "Bạn đang giữ " + maxActive + " chuyến chưa đi. Hoàn thành hoặc hủy bớt trước khi đặt thêm.");
        }
        if (bookings.countByUserIdAndCancelReasonAndUpdatedAtAfter(userId, "USER_CANCELLED", now.minus(Duration.ofDays(7))) >= maxCancels) {
            throw ApiException.forbidden("Bạn đã hủy " + maxCancels + " chỗ trong 7 ngày. Tạm thời không thể đặt thêm, vui lòng thử lại sau.");
        }
        if (Booking.CASH.equals(paymentMethod)
                && bookings.countByUserIdAndRideStatusAndCreatedAtAfter(userId, Booking.NO_SHOW, now.minus(Duration.ofDays(60))) >= noShowLimit) {
            throw ApiException.forbidden("Tài khoản có " + noShowLimit + " lần đặt chỗ nhưng không đi. Vui lòng thanh toán trực tuyến.");
        }
    }
}
