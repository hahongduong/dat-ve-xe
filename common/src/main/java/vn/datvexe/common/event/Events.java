package vn.datvexe.common.event;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Hop dong su kien (event contract) giua cac service.
 * Duoc serialize thanh JSON va gui qua Kafka; key cua message ghi o comment tung event.
 */
public final class Events {
    private Events() {}

    public static String newId() { return UUID.randomUUID().toString(); }

    /** trip-service -> booking-service. Key: tripId. Khoi tao kho ghe cho chuyen moi. */
    public record TripCreated(String eventId, Instant occurredAt, long tripId, long routeId, long operatorId,
                              int seatCount, int stopCount, Instant departureTime) implements DomainEvent {}

    /** trip-service -> booking-service. Key: tripId. Nha xe huy chuyen -> huy moi ve cua chuyen, hoan TOAN BO tien. */
    public record TripCancelled(String eventId, Instant occurredAt, long tripId, long operatorId, String reason)
            implements DomainEvent {}

    /** booking-service -> payment-service, realtime. Key: bookingId. Buoc 1 cua Saga dat ve. */
    public record BookingCreated(String eventId, Instant occurredAt, long bookingId, long userId, String userEmail,
                                 long tripId, List<Integer> seatNos, int fromStop, int toStop,
                                 BigDecimal amount, Instant holdExpiresAt) implements DomainEvent {}

    /** booking-service -> notification, realtime. Key: bookingId. */
    public record BookingConfirmed(String eventId, Instant occurredAt, long bookingId, long userId, String userEmail,
                                   long tripId, List<Integer> seatNos, int fromStop, int toStop,
                                   String ticketCode, BigDecimal amount) implements DomainEvent {}

    /**
     * booking-service -> payment (hoan tien neu can), notification, realtime. Key: bookingId.
     * refundAmount: so tien hoan (khach tu huy: chi hoan gia ve, giu phi dich vu; loi he thong: hoan toan bo).
     */
    public record BookingCancelled(String eventId, Instant occurredAt, long bookingId, long userId, String userEmail,
                                   long tripId, String reason, boolean refundRequired, BigDecimal refundAmount)
            implements DomainEvent {}

    /** Trang thai 1 ghe: occupiedMask = OR cua cac chang da ban + dang giu. Bit k = chang k (diem dung k -> k+1). */
    public record SeatState(int seatNo, long soldMask, long heldMask) {}

    /** booking-service -> realtime. Key: tripId. Cap nhat so do ghe truc tiep. */
    public record SeatMapChanged(String eventId, Instant occurredAt, long tripId, List<SeatState> seats)
            implements DomainEvent {}

    /** payment-service -> realtime. Key: bookingId. Tra link thanh toan cho client qua WebSocket. */
    public record PaymentInitiated(String eventId, Instant occurredAt, long paymentId, long bookingId, long userId,
                                   BigDecimal amount, String paymentUrl) implements DomainEvent {}

    /** payment-service -> booking-service. Key: bookingId. */
    public record PaymentSucceeded(String eventId, Instant occurredAt, long paymentId, long bookingId,
                                   BigDecimal amount, String providerTxnId) implements DomainEvent {}

    /** payment-service -> booking-service. Key: bookingId. */
    public record PaymentFailed(String eventId, Instant occurredAt, long paymentId, long bookingId, String reason)
            implements DomainEvent {}

    /** payment-service -> notification. Key: bookingId. */
    public record PaymentRefunded(String eventId, Instant occurredAt, long paymentId, long bookingId,
                                  BigDecimal amount) implements DomainEvent {}

    /** tracking-service -> realtime. Key: tripId. Vi tri GPS xe. */
    public record VehicleLocation(String eventId, Instant occurredAt, long tripId, String vehicleId,
                                  double lat, double lng, double speedKmh, double heading) implements DomainEvent {}

    /** Mot diem dung trong lo trinh xe ghep. type = PICKUP | DROPOFF. */
    public record PoolStop(long requestId, String type, double lat, double lng, Instant eta) {}

    /** ridepool-service -> realtime, notification. Key: requestId. Khach da duoc ghep xe. */
    public record RidePoolMatched(String eventId, Instant occurredAt, long requestId, long userId, long poolTripId,
                                  String vehicleId, Instant pickupEta, int coRiders) implements DomainEvent {}

    /** ridepool-service -> realtime. Key: poolTripId. Lo trinh thay doi (co khach moi chen vao). */
    public record RidePoolRouteUpdated(String eventId, Instant occurredAt, long poolTripId, String vehicleId,
                                       List<PoolStop> stops) implements DomainEvent {}
}
