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
import vn.datvexe.booking.domain.Repositories.TripSeatRepo;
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
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.stream.IntStream;

/**
 * Dat cho xe ghep (1 chang duy nhat: diem don -> diem tra, from = 0, to = 1).
 *
 *   POST /bookings -> chong dat ao (BookingGuard) -> bao gia qua Feign (chuyen phai OPEN = tai xe da xac nhan chay)
 *                  -> giu ghe tren Redis (Lua, atomic; tu xep ghe neu khach khong chon)
 *                  -> ONLINE: don PENDING_PAYMENT + outbox BookingCreated (Saga thanh toan nhu cu)
 *                     CASH  : ghi ban ghe tren MySQL ngay, don CONFIRMED + BookingConfirmed (khach tra tai xe)
 *                  -> loi o buoc luu: bu tru, nha ghe tren Redis.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BookingService {
    static final int FROM = 0, TO = 1, STOPS = 2;
    static final long MASK = SegmentMask.of(FROM, TO);

    private final BookingRepo bookings;
    private final TripInventoryRepo inventories;
    private final TripSeatRepo tripSeats;
    private final SeatHoldStore holds;
    private final TripClient tripClient;
    private final OutboxWriter outbox;
    private final SeatMapPublisher seatMap;
    private final TransactionTemplate tx;
    private final SagaHandler saga;
    private final BookingGuard guard;

    @Value("${app.booking.hold-ttl:10m}") private Duration holdTtl;
    @Value("${app.booking.cancel-before-departure:1h}") private Duration cancelBefore;

    public BookingView create(CurrentUser user, CreateBookingRequest r, String idempotencyKey, String ip) {
        user.require(Roles.CUSTOMER);
        if (idempotencyKey != null) {
            var existing = bookings.findByUserIdAndIdempotencyKey(user.id(), idempotencyKey);
            if (existing.isPresent()) return view(existing.get());
        }
        String method = r.paymentMethod() == null ? Booking.CASH : r.paymentMethod();
        guard.check(user.id(), ip, r.tripId(), method);

        int wanted = r.seatNos() != null && !r.seatNos().isEmpty() ? r.seatNos().size() : r.seats();
        TripClient.Quote q = tripClient.quote(r.tripId(), r.pickupAreaId(), r.dropoffAreaId(), wanted, r.wholeCar());
        if (!"OPEN".equals(q.tripStatus())) {
            throw ApiException.conflict("TRIP_NOT_BOOKABLE", "PICKING_UP".equals(q.tripStatus()) || "RUNNING".equals(q.tripStatus())
                    ? "Tài xế đã bắt đầu đón khách, chuyến ngừng nhận chỗ" : "Chuyến không còn nhận khách");
        }
        if (q.boardAt().isBefore(Instant.now())) throw ApiException.conflict("TRIP_NOT_BOOKABLE", "Chuyến đã qua giờ xuất phát");
        TripInventory trip = inventory(q);
        if (trip.isCancelled()) throw ApiException.conflict("TRIP_NOT_BOOKABLE", "Chuyến đã bị hủy");

        List<Integer> all = IntStream.rangeClosed(1, trip.getSeatCount()).boxed().toList();
        String holdId = UUID.randomUUID().toString();
        List<Integer> seats = null;
        for (int attempt = 0; attempt < 3 && seats == null; attempt++) {
            List<Integer> pick;
            if (r.wholeCar()) pick = all;
            else if (r.seatNos() != null && !r.seatNos().isEmpty()) {
                pick = r.seatNos().stream().distinct().sorted().toList();
                if (pick.stream().anyMatch(s -> s > trip.getSeatCount())) throw ApiException.badRequest("INVALID_SEAT", "Số ghế không tồn tại");
            } else pick = autoPick(trip, wanted);
            Integer conflict = holds.hold(trip.getTripId(), pick, MASK, holdId, holdTtl);
            if (conflict == null) seats = pick;
            else if (r.wholeCar()) throw ApiException.conflict("SEAT_TAKEN", "Chuyến đã có khách khác, không thể bao xe");
            else if (r.seatNos() != null && !r.seatNos().isEmpty()) throw ApiException.conflict("SEAT_TAKEN", "Ghế " + conflict + " vừa có người đặt, vui lòng chọn ghế khác");
            // tu xep: co nguoi vua dat cung luc -> thu lai voi danh sach ghe moi
        }
        if (seats == null) throw ApiException.conflict("SEAT_TAKEN", "Chuyến vừa hết chỗ");
        List<Integer> held = seats;
        boolean cash = Booking.CASH.equals(method);
        try {
            return tx.execute(s -> {
                Booking b = new Booking();
                b.setUserId(user.id());
                b.setUserEmail(user.email());
                b.setTripId(trip.getTripId());
                b.setFromStop(FROM);
                b.setToStop(TO);
                b.setSegmentMask(MASK);
                b.setSeatNos(new ArrayList<>(held));
                b.setPassengers(held.size());
                b.setWholeCar(r.wholeCar());
                b.setRouteName(q.routeName());
                b.setDepartureTime(q.boardAt());
                b.setPickupAreaId(q.pickupAreaId()); b.setPickupAreaName(q.pickupAreaName()); b.setPickupAddress(r.pickupAddress().trim());
                b.setDropoffAreaId(q.dropoffAreaId()); b.setDropoffAreaName(q.dropoffAreaName()); b.setDropoffAddress(r.dropoffAddress().trim());
                b.setContactName(r.contactName().trim());
                b.setContactPhone(r.contactPhone().trim());
                b.setNote(r.note());
                b.setPaymentMethod(method);
                b.setClientIp(ip);
                applyPricing(b, q);
                b.setHoldId(holdId);
                b.setHoldExpiresAt(Instant.now().plus(holdTtl));
                b.setIdempotencyKey(idempotencyKey);
                b.setStatus(BookingStatus.PENDING_PAYMENT);
                bookings.save(b);
                if (cash) {
                    saga.confirmSeats(b); // ghi ban tren MySQL ngay; ghe vua bi chiem -> loi -> rollback + nha ghe
                } else {
                    outbox.append(Topics.BOOKING_CREATED, b.getId(), new Events.BookingCreated(Events.newId(), Instant.now(),
                            b.getId(), b.getUserId(), b.getUserEmail(), b.getTripId(), held, FROM, TO, b.getAmount(), b.getHoldExpiresAt()));
                    seatMap.publish(trip.getTripId(), held);
                }
                return view(b);
            });
        } catch (RuntimeException e) {
            holds.release(trip.getTripId(), held, holdId); // bu tru: khong de ghe bi giu "mo coi"
            if (e instanceof SagaHandler.SeatLostException) throw ApiException.conflict("SEAT_TAKEN", "Ghế vừa có người đặt, vui lòng thử lại");
            if (e instanceof org.springframework.dao.DataIntegrityViolationException && idempotencyKey != null) {
                return bookings.findByUserIdAndIdempotencyKey(user.id(), idempotencyKey).map(BookingService::view).orElseThrow(() -> e);
            }
            throw e;
        }
    }

    /** Kho ghe thuong duoc tao tu su kien trip.created; neu su kien chua toi thi tao luon tu bao gia (cung du lieu). */
    private TripInventory inventory(TripClient.Quote q) {
        return inventories.findById(q.tripId()).orElseGet(() -> tx.execute(s -> {
            inventories.insertIgnore(q.tripId(), q.operatorId(), q.seatCount(), STOPS, q.boardAt());
            tripSeats.initSeats(q.tripId(), q.seatCount());
            return inventories.findById(q.tripId()).orElseThrow();
        }));
    }

    /** Tu xep ghe: uu tien ghe so nho (gan tai xe, de len xuong), xep lien nhau cho nhom. */
    private List<Integer> autoPick(TripInventory trip, int n) {
        List<Integer> free = holds.snapshot(trip.getTripId(), IntStream.rangeClosed(1, trip.getSeatCount()).boxed().toList()).stream()
                .filter(s -> s.isFree(MASK)).map(SeatHoldStore.SeatSnapshot::seatNo).toList();
        if (free.size() < n) throw ApiException.conflict("NOT_ENOUGH_SEATS", "Chuyến chỉ còn " + free.size() + " chỗ trống");
        return free.subList(0, n);
    }

    /**
     * Tien: tien xe (gia ghe x so ghe hoac gia bao xe, + phu thu khu vuc) + phi dich vu.
     * Hoa hong nen tang = tien xe x ty le; tai xe thuc nhan phan con lai. Lam tron toi dong.
     */
    static void applyPricing(Booking b, TripClient.Quote q) {
        BigDecimal ticket = q.ticketAmount();
        BigDecimal fee = q.serviceFee() == null ? BigDecimal.ZERO : q.serviceFee();
        BigDecimal commission = ticket.multiply(q.commissionRate()).setScale(0, RoundingMode.HALF_UP);
        b.setOperatorId(q.operatorId());
        b.setSurcharge(q.surcharge() == null ? BigDecimal.ZERO : q.surcharge());
        b.setTicketAmount(ticket);
        b.setServiceFee(fee);
        b.setAmount(ticket.add(fee));
        b.setCommissionRate(q.commissionRate());
        b.setCommissionAmount(commission);
        b.setOperatorPayout(ticket.subtract(commission));
    }

    /** Khach huy: don chua thanh toan -> nha ghe; ve da xac nhan -> tra ghe (+ hoan tien neu da tra online). */
    public BookingView cancel(CurrentUser user, long bookingId) {
        return tx.execute(s -> {
            Booking b = get(bookingId);
            checkOwner(user, b);
            switch (b.getStatus()) {
                case CANCELLED -> { return view(b); }
                case PENDING_PAYMENT -> saga.cancelPending(b, "USER_CANCELLED");
                case CONFIRMED -> {
                    if (b.getBoardedAt() != null) throw ApiException.conflict("ALREADY_BOARDED", "Bạn đã lên xe, không thể hủy");
                    if (Instant.now().isAfter(b.getDepartureTime().minus(cancelBefore))) {
                        throw ApiException.conflict("TOO_LATE_TO_CANCEL", "Chỉ được hủy trước giờ xuất phát " + cancelBefore.toMinutes() + " phút. Vui lòng gọi tài xế.");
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

    /** So do ghe cua chuyen (cong khai). */
    public SeatMapView seatMap(long tripId) {
        TripInventory trip = inventories.findById(tripId).orElse(null);
        if (trip == null) return new SeatMapView(tripId, 0, STOPS, FROM, TO, MASK, -1, List.of()); // chua co kho: client dung so ghe cua chuyen
        List<Integer> all = IntStream.rangeClosed(1, trip.getSeatCount()).boxed().toList();
        List<SeatView> seats = holds.snapshot(tripId, all).stream()
                .map(s -> new SeatView(s.seatNo(), !trip.isCancelled() && s.isFree(MASK), s.soldMask(), s.heldMask())).toList();
        int available = (int) seats.stream().filter(SeatView::available).count();
        return new SeatMapView(tripId, trip.getSeatCount(), STOPS, FROM, TO, MASK, available, seats);
    }

    /** So cho trong cua nhieu chuyen cung luc (toi da 60). */
    public Availability availability(List<Long> tripIds) {
        Map<Long, Integer> out = new LinkedHashMap<>();
        for (TripInventory t : inventories.findAllById(tripIds.stream().distinct().limit(60).toList())) {
            List<Integer> all = IntStream.rangeClosed(1, t.getSeatCount()).boxed().toList();
            out.put(t.getTripId(), t.isCancelled() ? 0 : (int) holds.snapshot(t.getTripId(), all).stream().filter(s -> s.isFree(MASK)).count());
        }
        return new Availability(out);
    }

    private Booking get(long id) { return bookings.findById(id).orElseThrow(() -> ApiException.notFound("Đơn đặt chỗ")); }

    private static void checkOwner(CurrentUser u, Booking b) {
        if (b.getUserId() != u.id() && !u.has(Roles.ADMIN)) throw ApiException.notFound("Đơn đặt chỗ");
    }

    public static BookingView view(Booking b) {
        return new BookingView(b.getId(), b.getTripId(), List.copyOf(b.getSeatNos()), b.getPassengers(), b.isWholeCar(),
                b.getRouteName(), b.getDepartureTime(),
                b.getPickupAreaId(), b.getPickupAreaName(), b.getPickupAddress(),
                b.getDropoffAreaId(), b.getDropoffAreaName(), b.getDropoffAddress(),
                b.getContactName(), b.getContactPhone(), b.getNote(),
                b.getSurcharge(), b.getTicketAmount(), b.getServiceFee(), b.getAmount(),
                b.getPaymentMethod(), b.isCashCollected(), b.getStatus().name(), b.getRideStatus(),
                b.getHoldExpiresAt(), b.getTicketCode(), b.getCancelReason(), b.getRefundAmount(), b.getCreatedAt());
    }
}
