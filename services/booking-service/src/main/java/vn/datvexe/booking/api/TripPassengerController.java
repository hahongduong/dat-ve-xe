package vn.datvexe.booking.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import vn.datvexe.booking.domain.Booking;
import vn.datvexe.booking.domain.BookingStatus;
import vn.datvexe.booking.domain.Repositories.BookingRepo;
import vn.datvexe.booking.domain.Repositories.TripInventoryRepo;
import vn.datvexe.booking.domain.TripInventory;
import vn.datvexe.booking.service.BookingService;
import vn.datvexe.common.export.Xlsx;
import vn.datvexe.common.security.Roles;
import vn.datvexe.common.web.ApiException;
import vn.datvexe.common.web.CurrentUser;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Danh sach khach cua 1 chuyen cho TAI XE chay chuyen do (va ADMIN): goi dien, dia chi don / tra,
 * cap nhat da don / da tra / khach khong den, xac nhan da thu tien mat.
 * Duong dan /api/bookings/manage/** -> gateway luon doi dang nhap.
 */
@RestController
@RequestMapping("/api/bookings/manage/trips/{tripId}")
@RequiredArgsConstructor
public class TripPassengerController {
    public static final Map<String, String> RIDE = Map.of(Booking.WAITING, "Chờ đón", Booking.PICKED_UP, "Đã đón",
            Booking.DROPPED_OFF, "Đã trả", Booking.NO_SHOW, "Không đến");

    private final BookingRepo bookings;
    private final TripInventoryRepo inventories;

    public record RideStatusRequest(@Pattern(regexp = "WAITING|PICKED_UP|DROPPED_OFF|NO_SHOW") String status) {}
    public record CheckInRequest(@NotBlank String ticketCode) {}

    @GetMapping("/passengers")
    public List<BookingDtos.BookingView> passengers(CurrentUser u, @PathVariable long tripId) {
        checkAccess(u, tripId);
        return bookings.findByTripIdAndStatusOrderByIdAsc(tripId, BookingStatus.CONFIRMED).stream().map(BookingService::view).toList();
    }

    @PostMapping("/passengers/{bookingId}/ride-status")
    @Transactional
    public BookingDtos.BookingView rideStatus(CurrentUser u, @PathVariable long tripId, @PathVariable long bookingId,
                                              @Valid @RequestBody RideStatusRequest r) {
        Booking b = own(u, tripId, bookingId);
        if (Booking.NO_SHOW.equals(r.status()) && b.getDepartureTime().isAfter(Instant.now().plusSeconds(15 * 60))) {
            throw ApiException.conflict("TOO_EARLY", "Chỉ đánh dấu khách không đến khi gần tới giờ đón");
        }
        b.setRideStatus(r.status());
        if (Booking.PICKED_UP.equals(r.status()) && b.getBoardedAt() == null) b.setBoardedAt(Instant.now());
        if (Booking.WAITING.equals(r.status())) b.setBoardedAt(null);
        return BookingService.view(b);
    }

    /** Tai xe xac nhan da thu tien mat cua khach. */
    @PostMapping("/passengers/{bookingId}/cash-collected")
    @Transactional
    public BookingDtos.BookingView cashCollected(CurrentUser u, @PathVariable long tripId, @PathVariable long bookingId) {
        Booking b = own(u, tripId, bookingId);
        if (!b.isCash()) throw ApiException.badRequest("NOT_CASH", "Khách đã thanh toán trực tuyến");
        b.setCashCollected(true);
        return BookingService.view(b);
    }

    /** Soat ve bang ma ve (khach dua ma tren app). */
    @PostMapping("/check-in")
    @Transactional
    public BookingDtos.BookingView checkIn(CurrentUser u, @PathVariable long tripId, @Valid @RequestBody CheckInRequest r) {
        checkAccess(u, tripId);
        Booking b = bookings.findByTripIdAndTicketCode(tripId, r.ticketCode().trim().toUpperCase())
                .orElseThrow(() -> ApiException.notFound("Vé của chuyến này"));
        if (b.getStatus() != BookingStatus.CONFIRMED) throw ApiException.conflict("TICKET_INVALID", "Vé đã bị hủy");
        if (b.getBoardedAt() != null) throw ApiException.conflict("ALREADY_BOARDED", "Vé này đã được soát trước đó");
        b.setBoardedAt(Instant.now());
        b.setRideStatus(Booking.PICKED_UP);
        return BookingService.view(b);
    }

    /** Danh sach khach (Excel) de in / gui. */
    @GetMapping("/manifest")
    public ResponseEntity<byte[]> manifest(CurrentUser u, @PathVariable long tripId) throws IOException {
        checkAccess(u, tripId);
        List<Booking> list = bookings.findByTripIdAndStatusOrderByIdAsc(tripId, BookingStatus.CONFIRMED);
        String route = list.isEmpty() ? "Chuyến " + tripId : list.get(0).getRouteName();
        try (Xlsx x = new Xlsx()) {
            x.sheet("Danh sách khách", "DANH SÁCH KHÁCH - " + route,
                    list.isEmpty() ? "" : "Xuất phát " + Xlsx.format(list.get(0).getDepartureTime()),
                    List.of("Mã vé", "Ghế", "Số khách", "Họ tên", "SĐT", "Đón", "Trả", "Ghi chú", "Thanh toán", "Số tiền (đ)", "Trạng thái"),
                    list.stream().map(b -> List.<Object>of(b.getTicketCode(), b.isWholeCar() ? "Bao xe" : b.getSeatNos().toString(),
                            b.getPassengers(), b.getContactName(), b.getContactPhone(),
                            b.getPickupAreaName() + " - " + b.getPickupAddress(), b.getDropoffAreaName() + " - " + b.getDropoffAddress(),
                            b.getNote() == null ? "" : b.getNote(),
                            b.isCash() ? (b.isCashCollected() ? "Tiền mặt (đã thu)" : "Tiền mặt (chưa thu)") : "Đã trả online",
                            b.getAmount(), RIDE.getOrDefault(b.getRideStatus(), b.getRideStatus()))).toList(),
                    new boolean[]{false, false, true, false, false, false, false, false, false, true, false});
            return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, Xlsx.disposition("danh-sach-khach-" + tripId + ".xlsx"))
                    .header(HttpHeaders.CONTENT_TYPE, Xlsx.CONTENT_TYPE).body(x.bytes());
        }
    }

    private Booking own(CurrentUser u, long tripId, long bookingId) {
        checkAccess(u, tripId);
        Booking b = bookings.findById(bookingId).filter(x -> x.getTripId() == tripId)
                .orElseThrow(() -> ApiException.notFound("Khách của chuyến này"));
        if (b.getStatus() != BookingStatus.CONFIRMED) throw ApiException.conflict("TICKET_INVALID", "Vé đã bị hủy");
        return b;
    }

    private void checkAccess(CurrentUser u, long tripId) {
        u.require(Roles.DRIVER, Roles.ADMIN);
        TripInventory t = inventories.findById(tripId).orElseThrow(() -> ApiException.notFound("Chuyến xe (chưa có khách đặt)"));
        if (u.has(Roles.ADMIN)) return;
        if (u.operatorId() == null || !u.operatorId().equals(t.getOperatorId())) throw ApiException.forbidden("Chuyến không phải của bạn");
    }
}
