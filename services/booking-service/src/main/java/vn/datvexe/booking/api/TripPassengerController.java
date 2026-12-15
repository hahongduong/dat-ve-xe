package vn.datvexe.booking.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import vn.datvexe.booking.domain.Booking;
import vn.datvexe.booking.domain.BookingStatus;
import vn.datvexe.booking.domain.Repositories.BookingRepo;
import vn.datvexe.booking.domain.Repositories.TripInventoryRepo;
import vn.datvexe.booking.domain.TripInventory;
import vn.datvexe.common.security.Roles;
import vn.datvexe.common.web.ApiException;
import vn.datvexe.common.web.CurrentUser;

import java.time.Instant;
import java.util.List;

/**
 * Danh sach khach va soat ve cua 1 chuyen. Danh cho TAI XE / NHAN VIEN cua dung nha xe chay chuyen do, va ADMIN.
 * Duong dan /api/bookings/manage/** (khong nam duoi /api/bookings/trips/** cong khai) -> gateway luon doi dang nhap.
 */
@RestController
@RequestMapping("/api/bookings/manage/trips/{tripId}")
@RequiredArgsConstructor
public class TripPassengerController {
    private final BookingRepo bookings;
    private final TripInventoryRepo inventories;

    public record PassengerView(long bookingId, List<Integer> seatNos, int fromStop, int toStop, String ticketCode,
                                Instant boardedAt) {}

    public record CheckInRequest(@NotBlank String ticketCode) {}

    /** Ve da xuat cua chuyen, xep theo diem len xe. */
    @GetMapping("/passengers")
    public List<PassengerView> passengers(CurrentUser u, @PathVariable long tripId) {
        checkAccess(u, tripId);
        return bookings.findByTripIdAndStatusOrderByFromStopAsc(tripId, BookingStatus.CONFIRMED).stream()
                .map(TripPassengerController::view).toList();
    }

    /** Soat ve: nhap / quet ma ve -> danh dau khach da len xe. Soat lai lan 2 bao loi de tai xe biet ve da dung. */
    @PostMapping("/check-in")
    @Transactional
    public PassengerView checkIn(CurrentUser u, @PathVariable long tripId, @Valid @RequestBody CheckInRequest r) {
        checkAccess(u, tripId);
        Booking b = bookings.findByTripIdAndTicketCode(tripId, r.ticketCode().trim().toUpperCase())
                .orElseThrow(() -> ApiException.notFound("Ve cua chuyen nay"));
        if (b.getStatus() != BookingStatus.CONFIRMED) throw ApiException.conflict("TICKET_INVALID", "Ve da bi huy");
        if (b.getBoardedAt() != null) throw ApiException.conflict("ALREADY_BOARDED", "Ve nay da duoc soat truoc do");
        b.setBoardedAt(Instant.now());
        return view(b);
    }

    private void checkAccess(CurrentUser u, long tripId) {
        u.require(Roles.DRIVER, Roles.OPERATOR, Roles.ADMIN);
        TripInventory t = inventories.findById(tripId).orElseThrow(() -> ApiException.notFound("Chuyen xe"));
        if (u.has(Roles.ADMIN)) return;
        if (u.operatorId() == null || !u.operatorId().equals(t.getOperatorId())) {
            throw ApiException.forbidden("Chuyen khong thuoc nha xe cua ban");
        }
    }

    private static PassengerView view(Booking b) {
        return new PassengerView(b.getId(), b.getSeatNos(), b.getFromStop(), b.getToStop(), b.getTicketCode(), b.getBoardedAt());
    }
}
