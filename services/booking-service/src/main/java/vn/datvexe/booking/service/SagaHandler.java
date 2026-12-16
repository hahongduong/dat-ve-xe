package vn.datvexe.booking.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.datvexe.booking.domain.Booking;
import vn.datvexe.booking.domain.BookingStatus;
import vn.datvexe.booking.domain.Repositories.BookingRepo;
import vn.datvexe.booking.domain.Repositories.TripInventoryRepo;
import vn.datvexe.booking.domain.Repositories.TripSeatRepo;
import vn.datvexe.booking.inventory.SeatHoldStore;
import vn.datvexe.common.event.Events;
import vn.datvexe.common.event.Topics;
import vn.datvexe.outbox.OutboxWriter;

import java.security.SecureRandom;
import java.time.Instant;

/**
 * Cac buoc sau cua Saga (choreography) - phan ung voi su kien tu payment-service va job het han.
 *
 *  PaymentSucceeded -> confirm(): kiem tra Redis -> UPDATE co dieu kien tren MySQL -> CONFIRMED
 *                      (neu ghe da mat do het han roi bi nguoi khac mua: CANCELLED + yeu cau hoan tien)
 *  PaymentFailed    -> cancelPending(): CANCELLED, nha ghe
 *  Het 10 phut      -> cancelPending("HOLD_EXPIRED")
 * Moi ham deu chay trong transaction cua nguoi goi va idempotent theo trang thai don.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SagaHandler {
    private static final SecureRandom RNG = new SecureRandom();
    private static final char[] ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".toCharArray();

    private final BookingRepo bookings;
    private final TripInventoryRepo inventories;
    private final TripSeatRepo seats;
    private final SeatHoldStore holds;
    private final OutboxWriter outbox;
    private final SeatMapPublisher seatMap;

    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    public void onPaymentSucceeded(long bookingId) {
        Booking b = bookings.findById(bookingId).orElse(null);
        if (b == null || b.getStatus() == BookingStatus.CONFIRMED) return; // idempotent
        if (b.getStatus() == BookingStatus.CANCELLED && !"HOLD_EXPIRED".equals(b.getCancelReason())) {
            // Khach da tu huy / thanh toan loi truoc do ma tien van ve -> hoan tien
            publishCancelled(b, true);
            return;
        }
        // Chuyen da bi nha xe huy (don tao dung luc dang huy, roi khach moi tra tien) -> khong xuat ve, hoan toan bo
        if (inventories.findById(b.getTripId()).map(t -> t.isCancelled()).orElse(false)) {
            cancelPending(b, TRIP_CANCELLED, true);
            return;
        }
        // 1) Redis: hold con, hoac het han nhung chang van trong?
        Integer lost = holds.confirmCheck(b.getTripId(), b.getSeatNos(), b.getSegmentMask(), b.getHoldId());
        // 2) MySQL (nguon su that): UPDATE ... WHERE (sold_mask & mask) = 0
        if (lost != null) { markSeatLost(b); return; }
        confirmSeats(b);
    }

    /**
     * Ghi ban ghe tren MySQL (nguon su that) + xuat ve. Dung cho ve thanh toan online xong va ve TIEN MAT (xac nhan ngay).
     * Ghe da bi ban -> SeatLostException, transaction cua nguoi goi rollback toan bo.
     */
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    public void confirmSeats(Booking b) {
        for (int s : b.getSeatNos()) {
            if (seats.markSold(b.getTripId(), s, b.getSegmentMask()) != 1) {
                // Nem loi -> rollback TOAN BO (ke ca ghe da mark truoc do). Listener goi markSeatLost trong transaction moi.
                throw new SeatLostException(b.getId());
            }
        }
        b.setStatus(BookingStatus.CONFIRMED);
        b.setCancelReason(null);
        b.setTicketCode(ticketCode());
        outbox.append(Topics.BOOKING_CONFIRMED, b.getId(), new Events.BookingConfirmed(Events.newId(), Instant.now(),
                b.getId(), b.getUserId(), b.getUserEmail(), b.getTripId(), b.getSeatNos(), b.getFromStop(), b.getToStop(),
                b.getTicketCode(), b.getAmount()));
        AfterCommit.run(() -> holds.finalizeSale(b.getTripId(), b.getSeatNos(), b.getSegmentMask(), b.getHoldId()));
        seatMap.publish(b.getTripId(), b.getSeatNos());
    }

    public static final String TRIP_CANCELLED = "TRIP_CANCELLED";

    /**
     * Tai xe / quan tri huy chuyen (trip.cancelled): danh dau chuyen, huy moi don cua chuyen.
     *  - Don cho thanh toan: huy, nha ghe (chua mat tien).
     *  - Ve da xuat: huy, tra cho, hoan TOAN BO (loi phia nha xe, khong giu phi dich vu).
     * Idempotent: chay lai chi gap don da CANCELLED -> bo qua.
     */
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    public int onTripCancelled(long tripId) {
        inventories.findById(tripId).ifPresent(t -> t.setCancelled(true));
        var affected = bookings.findByTripIdAndStatusIn(tripId,
                java.util.List.of(BookingStatus.PENDING_PAYMENT, BookingStatus.CONFIRMED));
        for (Booking b : affected) {
            if (b.getStatus() == BookingStatus.CONFIRMED) cancelConfirmed(b, TRIP_CANCELLED);
            else cancelPending(b, TRIP_CANCELLED);
        }
        log.info("Chuyen {} bi huy: da huy {} don", tripId, affected.size());
        return affected.size();
    }

    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    public void onPaymentFailed(long bookingId) {
        bookings.findById(bookingId)
                .filter(b -> b.getStatus() == BookingStatus.PENDING_PAYMENT)
                .ifPresent(b -> cancelPending(b, "PAYMENT_FAILED"));
    }

    /** Huy don chua thanh toan: nha ghe tren Redis, khong hoan tien. */
    public void cancelPending(Booking b, String reason) { cancelPending(b, reason, false); }

    /** refund = true khi tien da ve (vd khach tra tien cho chuyen vua bi nha xe huy). */
    private void cancelPending(Booking b, String reason, boolean refund) {
        b.setStatus(BookingStatus.CANCELLED);
        b.setCancelReason(reason);
        publishCancelled(b, refund);
        AfterCommit.run(() -> holds.release(b.getTripId(), b.getSeatNos(), b.getHoldId()));
        seatMap.publish(b.getTripId(), b.getSeatNos());
    }

    /** Huy ve da ban: tra lai cac chang (DB truoc, Redis sau commit), yeu cau hoan tien. */
    public void cancelConfirmed(Booking b, String reason) {
        b.getSeatNos().forEach(s -> seats.unmarkSold(b.getTripId(), s, b.getSegmentMask()));
        b.setStatus(BookingStatus.CANCELLED);
        b.setCancelReason(reason);
        publishCancelled(b, true);
        AfterCommit.run(() -> holds.unsell(b.getTripId(), b.getSeatNos(), b.getSegmentMask()));
        seatMap.publish(b.getTripId(), b.getSeatNos());
    }

    private void publishCancelled(Booking b, boolean refund) {
        // Ve tien mat chua thu tien -> khong co gi de hoan
        if (b.isCash() && !b.isCashCollected()) refund = false;
        b.setRefundAmount(refund ? refundAmount(b) : null);
        outbox.append(Topics.BOOKING_CANCELLED, b.getId(), new Events.BookingCancelled(Events.newId(), Instant.now(),
                b.getId(), b.getUserId(), b.getUserEmail(), b.getTripId(), b.getCancelReason(), refund, b.getRefundAmount()));
    }

    /**
     * Chinh sach hoan tien: khach TU HUY -> hoan gia ve, nen tang giu phi dich vu.
     * Loi phia he thong (mat ghe sau khi tra tien, nha xe huy chuyen...) -> hoan TOAN BO.
     */
    static java.math.BigDecimal refundAmount(Booking b) {
        return "USER_CANCELLED".equals(b.getCancelReason()) ? b.getTicketAmount() : b.getAmount();
    }

    static String ticketCode() {
        StringBuilder sb = new StringBuilder("DVX-");
        for (int i = 0; i < 8; i++) sb.append(ALPHABET[RNG.nextInt(ALPHABET.length)]);
        return sb.toString();
    }

    /** Ghe da bi ban cho nguoi khac (sau khi hold het han) -> huy + hoan tien. */
    public void markSeatLost(Booking b) {
        b.setStatus(BookingStatus.CANCELLED);
        b.setCancelReason("SEAT_LOST_AFTER_EXPIRY");
        publishCancelled(b, true);
        AfterCommit.run(() -> holds.release(b.getTripId(), b.getSeatNos(), b.getHoldId()));
        log.warn("Don {} thanh toan xong nhung ghe da bi ban cho nguoi khac -> hoan tien", b.getId());
    }

    public static class SeatLostException extends RuntimeException {
        public final long bookingId;
        SeatLostException(long id) { super("Ghe cua don " + id + " da bi ban"); this.bookingId = id; }
    }
}
