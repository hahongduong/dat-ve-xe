package vn.datvexe.common.event;

/**
 * Tat ca Kafka topic trong he thong. Moi topic = 1 loai su kien.
 * Xem docs/SYSTEM_MAP.md muc "Kafka topics" de biet ai phat / ai nghe.
 */
public final class Topics {
    private Topics() {}

    public static final String TRIP_CREATED = "trip.created";
    public static final String TRIP_CANCELLED = "trip.cancelled";

    public static final String BOOKING_CREATED = "booking.created";
    public static final String BOOKING_CONFIRMED = "booking.confirmed";
    public static final String BOOKING_CANCELLED = "booking.cancelled";
    public static final String SEAT_MAP_CHANGED = "seat.map-changed";

    public static final String PAYMENT_INITIATED = "payment.initiated";
    public static final String PAYMENT_SUCCEEDED = "payment.succeeded";
    public static final String PAYMENT_FAILED = "payment.failed";
    public static final String PAYMENT_REFUNDED = "payment.refunded";

    public static final String VEHICLE_LOCATION = "tracking.location";

    public static final String RIDEPOOL_MATCHED = "ridepool.matched";
    public static final String RIDEPOOL_ROUTE_UPDATED = "ridepool.route-updated";
}
