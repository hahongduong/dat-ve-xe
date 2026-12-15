package vn.datvexe.booking.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import vn.datvexe.booking.api.BookingDtos.*;
import vn.datvexe.booking.client.TripClient;
import vn.datvexe.booking.domain.Booking;
import vn.datvexe.booking.domain.BookingStatus;
import vn.datvexe.booking.domain.Repositories.BookingRepo;
import vn.datvexe.booking.domain.Repositories.TripInventoryRepo;
import vn.datvexe.booking.domain.TripInventory;
import vn.datvexe.booking.inventory.SeatHoldStore;
import vn.datvexe.booking.inventory.SegmentMask;
import vn.datvexe.common.event.Events;
import vn.datvexe.common.event.Topics;
import vn.datvexe.common.security.Roles;
import vn.datvexe.common.web.ApiException;
import vn.datvexe.common.web.CurrentUser;
import vn.datvexe.outbox.OutboxWriter;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

/**
 * Buoc 1 cua Saga dat ve + truy van + huy ve.
 *
 *   POST /bookings -> (1) lay gia qua Feign -> (2) giu ghe tren Redis (Lua, atomic)
 *                  -> (3) luu don PENDING_PAYMENT + outbox BookingCreated (1 transaction)
 *                  -> (neu buoc 3 loi) bu tru: nha ghe tren Redis
 * Cac buoc sau (thanh toan OK/loi, het han) o SagaHandler.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BookingService {
    private final BookingRepo bookings;
    private final TripInventoryRepo inventories;
    private final SeatHoldStore holds;
    private final TripClient tripClient;
    private final OutboxWriter outbox;
    private final SeatMapPublisher seatMap;
    private final TransactionTemplate tx;
    private final SagaHandler saga;

    @Value("${app.booking.hold-ttl:10m}") private Duration holdTtl;
    @Value("${app.booking.cancel-before-departure:2h}") private Duration cancelBefore;

    public BookingView create(CurrentUser user, CreateBookingRequest r, String idempotencyKey) {
        if (idempotencyKey != null) {
            var existing = bookings.findByUserIdAndIdempotencyKey(user.id(), idempotencyKey);
            if (existing.isPresent()) return view(existing.get());
        }
        TripInventory trip = inventories.findById(r.tripId()).orElseThrow(() -> ApiException.notFound("Chuyen xe"));
        if (trip.isCancelled()) throw ApiException.conflict("TRIP_NOT_BOOKABLE", "Chuyen da bi nha xe huy");
        List<Integer> seats = r.seatNos().stream().distinct().sorted().toList();
        if (seats.stream().anyMatch(s -> s > trip.getSeatCount())) throw ApiException.badRequest("INVALID_SEAT", "So ghe khong ton tai");
        if (r.toStop() >= trip.getStopCount()) throw ApiException.badRequest("INVALID_SEGMENT", "Diem xuong khong ton tai");

        TripClient.Quote quote = tripClient.quote(r.tripId(), r.fromStop(), r.toStop());
        if (!"SCHEDULED".equals(quote.tripStatus()) || quote.boardAt().isBefore(Instant.now())) {
            throw ApiException.conflict("TRIP_NOT_BOOKABLE", "Chuyen da khoi hanh hoac bi huy");
        }
        long mask = SegmentMask.of(r.fromStop(), r.toStop());
        String holdId = UUID.randomUUID().toString();

        Integer conflict = holds.hold(trip.getTripId(), seats, mask, holdId, holdTtl);
        if (conflict != null) {
            throw ApiException.conflict("SEAT_TAKEN", "Ghe " + conflict + " da co nguoi dat tren chang nay");
        }
        try {
            return tx.execute(s -> {
                Booking b = new Booking();
                b.setUserId(user.id());
                b.setUserEmail(user.email());
                b.setTripId(trip.getTripId());
                b.setFromStop(r.fromStop());
                b.setToStop(r.toStop());
                b.setSegmentMask(mask);
                b.setSeatNos(new java.util.ArrayList<>(seats));
                applyPricing(b, quote, seats.size());
                b.setStatus(BookingStatus.PENDING_PAYMENT);
                b.setHoldId(holdId);
                b.setHoldExpiresAt(Instant.now().plus(holdTtl));
                b.setIdempotencyKey(idempotencyKey);
                bookings.save(b);
                outbox.append(Topics.BOOKING_CREATED, b.getId(), new Events.BookingCreated(Events.newId(), Instant.now(),
                        b.getId(), b.getUserId(), b.getUserEmail(), b.getTripId(), seats, b.getFromStop(), b.getToStop(),
                        b.getAmount(), b.getHoldExpiresAt()));
                seatMap.publish(trip.getTripId(), seats);
                return view(b);
            });
        } catch (RuntimeException e) {
            holds.release(trip.getTripId(), seats, holdId); // bu tru: khong de ghe bi giu "mo coi"
            if (e instanceof org.springframework.dao.DataIntegrityViolationException && idempotencyKey != null) {
                return bookings.findByUserIdAndIdempotencyKey(user.id(), idempotencyKey).map(BookingService::view).orElseThrow(() -> e);
            }
            throw e;
        }
    }

    /**
     * Tach tien theo mo hinh san: khach tra ve + phi dich vu; nen tang giu phi dich vu + hoa hong,
     * phan con lai doi soat cho nha xe. Lam tron hoa hong toi dong (HALF_UP).
     */
    static void applyPricing(Booking b, TripClient.Quote q, int seatCount) {
        BigDecimal n = BigDecimal.valueOf(seatCount);
        BigDecimal ticket = q.pricePerSeat().multiply(n);
        BigDecimal fee = q.serviceFeePerSeat().multiply(n);
        BigDecimal commission = ticket.multiply(q.commissionRate()).setScale(0, java.math.RoundingMode.HALF_UP);
        b.setOperatorId(q.operatorId());
        b.setTicketAmount(ticket);
        b.setServiceFee(fee);
        b.setAmount(ticket.add(fee));
        b.setCommissionRate(q.commissionRate());
        b.setCommissionAmount(commission);
        b.setOperatorPayout(ticket.subtract(commission));
    }

    /** Khach huy: don chua thanh toan -> nha ghe; ve da xac nhan -> tra chang + yeu cau hoan tien. */
    public BookingView cancel(CurrentUser user, long bookingId) {
        return tx.execute(s -> {
            Booking b = get(bookingId);
            checkOwner(user, b);
            TripInventory trip = inventories.findById(b.getTripId()).orElseThrow();
            switch (b.getStatus()) {
                case CANCELLED -> { return view(b); }
                case PENDING_PAYMENT -> saga.cancelPending(b, "USER_CANCELLED");
                case CONFIRMED -> {
                    if (Instant.now().isAfter(trip.getDepartureTime().minus(cancelBefore))) {
                        throw ApiException.conflict("TOO_LATE_TO_CANCEL", "Chi duoc huy truoc gio khoi hanh " + cancelBefore.toHours() + " gio");
                    }
                    saga.cancelConfirmed(b, "USER_CANCELLED");
                }
            }
            return view(b);
        });
    }

    public BookingView find(CurrentUser user, long id) {
        Booking b = get(id);
        checkOwner(user, b);
        return view(b);
    }

    public List<BookingView> mine(CurrentUser user) {
        return bookings.findByUserIdOrderByCreatedAtDesc(user.id(), PageRequest.of(0, 50)).stream().map(BookingService::view).toList();
    }

    /** So do ghe cho chang from->to: ghe nao con trong tren TAT CA cac chang trong khoang do. */
    public SeatMapView seatMap(long tripId, int from, int to) {
        TripInventory trip = inventories.findById(tripId).orElseThrow(() -> ApiException.notFound("Chuyen xe"));
        if (to <= 0 || to >= trip.getStopCount()) to = trip.getStopCount() - 1;
        if (from < 0 || from >= to) from = 0;
        long mask = SegmentMask.of(from, to);
        List<Integer> all = IntStream.rangeClosed(1, trip.getSeatCount()).boxed().toList();
        List<SeatView> seats = holds.snapshot(tripId, all).stream()
                .map(s -> new SeatView(s.seatNo(), s.isFree(mask), s.soldMask(), s.heldMask())).toList();
        int available = (int) seats.stream().filter(SeatView::available).count();
        return new SeatMapView(tripId, trip.getSeatCount(), trip.getStopCount(), from, to, mask, available, seats);
    }

    private Booking get(long id) { return bookings.findById(id).orElseThrow(() -> ApiException.notFound("Don dat ve")); }

    private static void checkOwner(CurrentUser u, Booking b) {
        if (b.getUserId() != u.id() && !u.has(Roles.ADMIN)) throw ApiException.notFound("Don dat ve");
    }

    static BookingView view(Booking b) {
        return new BookingView(b.getId(), b.getTripId(), List.copyOf(b.getSeatNos()), b.getFromStop(), b.getToStop(),
                b.getTicketAmount(), b.getServiceFee(), b.getAmount(), b.getStatus().name(), b.getHoldExpiresAt(),
                b.getTicketCode(), b.getCancelReason(), b.getRefundAmount(), b.getCreatedAt());
    }
}
