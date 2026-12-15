package vn.datvexe.payment.messaging;

import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import vn.datvexe.common.event.EventJson;
import vn.datvexe.common.event.Events;
import vn.datvexe.common.event.Topics;
import vn.datvexe.outbox.IdempotencyGuard;
import vn.datvexe.payment.service.PaymentService;

@Component
@RequiredArgsConstructor
public class PaymentListeners {
    private final TransactionTemplate tx;
    private final IdempotencyGuard guard;
    private final PaymentService payments;

    @KafkaListener(topics = Topics.BOOKING_CREATED)
    public void onBookingCreated(String json) {
        var e = EventJson.read(json, Events.BookingCreated.class);
        tx.executeWithoutResult(s -> { if (guard.firstTime(e.eventId(), "booking-created")) payments.onBookingCreated(e); });
    }

    @KafkaListener(topics = Topics.BOOKING_CANCELLED)
    public void onBookingCancelled(String json) {
        var e = EventJson.read(json, Events.BookingCancelled.class);
        tx.executeWithoutResult(s -> { if (guard.firstTime(e.eventId(), "booking-cancelled")) payments.onBookingCancelled(e); });
    }
}
