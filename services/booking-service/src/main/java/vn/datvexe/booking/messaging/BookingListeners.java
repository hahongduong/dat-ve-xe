package vn.datvexe.booking.messaging;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import vn.datvexe.booking.domain.Repositories.BookingRepo;
import vn.datvexe.booking.domain.Repositories.TripInventoryRepo;
import vn.datvexe.booking.domain.Repositories.TripSeatRepo;
import vn.datvexe.booking.domain.TripInventory;
import vn.datvexe.booking.service.SagaHandler;
import vn.datvexe.common.event.EventJson;
import vn.datvexe.common.event.Events;
import vn.datvexe.common.event.Topics;
import vn.datvexe.outbox.IdempotencyGuard;

/** Diem vao tu Kafka. Moi handler: 1 transaction = (danh dau da xu ly + nghiep vu + outbox). */
@Slf4j
@Component
@RequiredArgsConstructor
public class BookingListeners {
    private final TransactionTemplate tx;
    private final IdempotencyGuard guard;
    private final TripInventoryRepo inventories;
    private final TripSeatRepo seats;
    private final BookingRepo bookings;
    private final SagaHandler saga;

    /** Khoi tao kho ghe khi trip-service tao chuyen moi. */
    @KafkaListener(topics = Topics.TRIP_CREATED)
    public void onTripCreated(String json) {
        var e = EventJson.read(json, Events.TripCreated.class);
        tx.executeWithoutResult(s -> {
            if (!guard.firstTime(e.eventId(), "trip-created")) return;
            TripInventory t = new TripInventory();
            t.setTripId(e.tripId());
            t.setOperatorId(e.operatorId());
            t.setSeatCount(e.seatCount());
            t.setStopCount(e.stopCount());
            t.setDepartureTime(e.departureTime());
            inventories.save(t);
            seats.initSeats(e.tripId(), e.seatCount());
        });
    }

    /** Nha xe huy chuyen -> huy moi don cua chuyen, ve da tra tien duoc hoan toan bo (payment-service nghe booking.cancelled). */
    @KafkaListener(topics = Topics.TRIP_CANCELLED)
    public void onTripCancelled(String json) {
        var e = EventJson.read(json, Events.TripCancelled.class);
        tx.executeWithoutResult(s -> {
            if (guard.firstTime(e.eventId(), "trip-cancelled")) saga.onTripCancelled(e.tripId());
        });
    }

    @KafkaListener(topics = Topics.PAYMENT_SUCCEEDED)
    public void onPaymentSucceeded(String json) {
        var e = EventJson.read(json, Events.PaymentSucceeded.class);
        try {
            tx.executeWithoutResult(s -> {
                if (guard.firstTime(e.eventId(), "payment-succeeded")) saga.onPaymentSucceeded(e.bookingId());
            });
        } catch (SagaHandler.SeatLostException lost) {
            // transaction tren da rollback sach -> ghi nhan huy + hoan tien trong transaction moi
            tx.executeWithoutResult(s -> {
                if (guard.firstTime(e.eventId(), "payment-succeeded")) {
                    bookings.findById(lost.bookingId).ifPresent(saga::markSeatLost);
                }
            });
        }
    }

    @KafkaListener(topics = Topics.PAYMENT_FAILED)
    public void onPaymentFailed(String json) {
        var e = EventJson.read(json, Events.PaymentFailed.class);
        tx.executeWithoutResult(s -> {
            if (guard.firstTime(e.eventId(), "payment-failed")) saga.onPaymentFailed(e.bookingId());
        });
    }
}
