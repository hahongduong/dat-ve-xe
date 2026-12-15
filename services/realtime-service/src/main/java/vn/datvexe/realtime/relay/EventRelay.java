package vn.datvexe.realtime.relay;

import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import vn.datvexe.common.event.EventJson;
import vn.datvexe.common.event.Events;
import vn.datvexe.common.event.Topics;

import java.util.Map;

/**
 * Kafka -> WebSocket. Moi instance realtime co consumer group RIENG (group-id co random uuid)
 * nen moi instance deu nhan DU su kien va day cho client dang noi vao chinh no -> scale ngang khong can sticky session.
 */
@Component
@RequiredArgsConstructor
public class EventRelay {
    private final SimpMessagingTemplate ws;
    private final SeatUpdateBatcher seats;
    private final LocationThrottler locations;

    public record BookingUpdate(String type, long bookingId, long tripId, String status, String ticketCode, String reason) {}

    @KafkaListener(topics = Topics.SEAT_MAP_CHANGED)
    public void seatMap(String json) { seats.add(EventJson.read(json, Events.SeatMapChanged.class)); }

    @KafkaListener(topics = Topics.VEHICLE_LOCATION)
    public void location(String json) { locations.add(EventJson.read(json, Events.VehicleLocation.class)); }

    @KafkaListener(topics = {Topics.BOOKING_CREATED, Topics.BOOKING_CONFIRMED, Topics.BOOKING_CANCELLED})
    public void booking(String json, @org.springframework.messaging.handler.annotation.Header(
            org.springframework.kafka.support.KafkaHeaders.RECEIVED_TOPIC) String topic) {
        BookingUpdate u;
        long userId;
        switch (topic) {
            case Topics.BOOKING_CREATED -> {
                var e = EventJson.read(json, Events.BookingCreated.class);
                userId = e.userId();
                u = new BookingUpdate("CREATED", e.bookingId(), e.tripId(), "PENDING_PAYMENT", null, null);
            }
            case Topics.BOOKING_CONFIRMED -> {
                var e = EventJson.read(json, Events.BookingConfirmed.class);
                userId = e.userId();
                u = new BookingUpdate("CONFIRMED", e.bookingId(), e.tripId(), "CONFIRMED", e.ticketCode(), null);
            }
            default -> {
                var e = EventJson.read(json, Events.BookingCancelled.class);
                userId = e.userId();
                u = new BookingUpdate("CANCELLED", e.bookingId(), e.tripId(), "CANCELLED", null, e.reason());
            }
        }
        ws.convertAndSendToUser(String.valueOf(userId), "/queue/bookings", u);
    }

    @KafkaListener(topics = Topics.PAYMENT_INITIATED)
    public void paymentInitiated(String json) {
        var e = EventJson.read(json, Events.PaymentInitiated.class);
        ws.convertAndSendToUser(String.valueOf(e.userId()), "/queue/payments",
                Map.of("bookingId", e.bookingId(), "paymentId", e.paymentId(), "amount", e.amount(), "paymentUrl", e.paymentUrl()));
    }

    @KafkaListener(topics = Topics.RIDEPOOL_MATCHED)
    public void rideMatched(String json) {
        var e = EventJson.read(json, Events.RidePoolMatched.class);
        ws.convertAndSendToUser(String.valueOf(e.userId()), "/queue/ridepool", e);
    }

    @KafkaListener(topics = Topics.RIDEPOOL_ROUTE_UPDATED)
    public void routeUpdated(String json) {
        var e = EventJson.read(json, Events.RidePoolRouteUpdated.class);
        ws.convertAndSend("/topic/ridepool/" + e.poolTripId(), e);
    }
}
