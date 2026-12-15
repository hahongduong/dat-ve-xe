package vn.datvexe.notification.messaging;

import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import vn.datvexe.common.event.EventJson;
import vn.datvexe.common.event.Events;
import vn.datvexe.common.event.Topics;
import vn.datvexe.notification.service.NotificationService;
import vn.datvexe.outbox.IdempotencyGuard;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

@Component
@RequiredArgsConstructor
public class NotificationListeners {
    private static final DateTimeFormatter HHMM = DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.of("Asia/Ho_Chi_Minh"));

    private final TransactionTemplate tx;
    private final IdempotencyGuard guard;
    private final NotificationService service;

    @KafkaListener(topics = Topics.BOOKING_CONFIRMED)
    public void confirmed(String json) {
        var e = EventJson.read(json, Events.BookingConfirmed.class);
        tx.executeWithoutResult(s -> { if (guard.firstTime(e.eventId(), "notify-confirmed")) service.ticketIssued(e); });
    }

    @KafkaListener(topics = Topics.BOOKING_CANCELLED)
    public void cancelled(String json) {
        var e = EventJson.read(json, Events.BookingCancelled.class);
        tx.executeWithoutResult(s -> { if (guard.firstTime(e.eventId(), "notify-cancelled")) service.bookingCancelled(e); });
    }

    @KafkaListener(topics = Topics.RIDEPOOL_MATCHED)
    public void rideMatched(String json) {
        var e = EventJson.read(json, Events.RidePoolMatched.class);
        tx.executeWithoutResult(s -> {
            if (guard.firstTime(e.eventId(), "notify-ride-matched")) {
                service.inApp(e.userId(), "RIDE_MATCHED", "Da ghep xe thanh cong",
                        "Xe " + e.vehicleId() + " se don ban luc khoang " + HHMM.format(e.pickupEta())
                                + (e.coRiders() > 0 ? " (di cung " + e.coRiders() + " khach khac)" : ""));
            }
        });
    }
}
