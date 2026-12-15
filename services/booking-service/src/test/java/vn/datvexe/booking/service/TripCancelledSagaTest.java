package vn.datvexe.booking.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import vn.datvexe.booking.domain.Booking;
import vn.datvexe.booking.domain.BookingStatus;
import vn.datvexe.booking.domain.Repositories.BookingRepo;
import vn.datvexe.booking.domain.Repositories.TripInventoryRepo;
import vn.datvexe.booking.domain.Repositories.TripSeatRepo;
import vn.datvexe.booking.domain.TripInventory;
import vn.datvexe.booking.inventory.SeatHoldStore;
import vn.datvexe.common.event.DomainEvent;
import vn.datvexe.common.event.Events;
import vn.datvexe.common.event.Topics;
import vn.datvexe.outbox.OutboxWriter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** Nha xe huy chuyen -> moi don cua chuyen bi huy; ve da tra tien duoc hoan TOAN BO (ke ca phi dich vu). */
class TripCancelledSagaTest {
    BookingRepo bookings = mock(BookingRepo.class);
    TripInventoryRepo inventories = mock(TripInventoryRepo.class);
    TripSeatRepo seats = mock(TripSeatRepo.class);
    SeatHoldStore holds = mock(SeatHoldStore.class);
    OutboxWriter outbox = mock(OutboxWriter.class);
    SeatMapPublisher seatMap = mock(SeatMapPublisher.class);
    SagaHandler saga = new SagaHandler(bookings, inventories, seats, holds, outbox, seatMap);
    TripInventory trip = new TripInventory();

    @BeforeEach
    void setUp() {
        trip.setTripId(7L);
        when(inventories.findById(7L)).thenReturn(Optional.of(trip));
    }

    static Booking booking(long id, BookingStatus status) {
        Booking b = new Booking();
        b.setId(id); b.setUserId(100 + id); b.setTripId(7L); b.setStatus(status);
        b.setSeatNos(new ArrayList<>(List.of((int) id))); b.setSegmentMask(0b11); b.setHoldId("h" + id);
        b.setTicketAmount(new BigDecimal("300000")); b.setServiceFee(new BigDecimal("6000")); b.setAmount(new BigDecimal("306000"));
        return b;
    }

    @Test
    void confirmedTicketsRefundedInFullAndPendingReleasedWithoutRefund() {
        Booking paid = booking(1, BookingStatus.CONFIRMED), pending = booking(2, BookingStatus.PENDING_PAYMENT);
        when(bookings.findByTripIdAndStatusIn(eq(7L), anyCollection())).thenReturn(List.of(paid, pending));

        assertThat(saga.onTripCancelled(7L)).isEqualTo(2);

        assertThat(trip.isCancelled()).isTrue();
        assertThat(paid.getStatus()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(paid.getCancelReason()).isEqualTo("TRIP_CANCELLED");
        assertThat(paid.getRefundAmount()).isEqualByComparingTo("306000"); // hoan ca phi dich vu
        verify(seats).unmarkSold(7L, 1, 0b11);                              // tra cho tren DB

        assertThat(pending.getStatus()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(pending.getRefundAmount()).isNull();                     // chua tra tien -> khong hoan

        ArgumentCaptor<DomainEvent> ev = ArgumentCaptor.forClass(DomainEvent.class);
        verify(outbox, times(2)).append(eq(Topics.BOOKING_CANCELLED), any(), ev.capture());
        var events = ev.getAllValues().stream().map(e -> (Events.BookingCancelled) e).toList();
        assertThat(events).extracting(Events.BookingCancelled::refundRequired).containsExactly(true, false);
    }

    @Test
    void paymentArrivingAfterTripCancelledIsRefundedNotTicketed() {
        trip.setCancelled(true);
        Booking late = booking(3, BookingStatus.PENDING_PAYMENT);
        when(bookings.findById(3L)).thenReturn(Optional.of(late));

        saga.onPaymentSucceeded(3L);

        assertThat(late.getStatus()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(late.getTicketCode()).isNull();
        assertThat(late.getRefundAmount()).isEqualByComparingTo("306000");
        verify(seats, never()).markSold(anyLong(), anyInt(), anyLong());
    }
}
