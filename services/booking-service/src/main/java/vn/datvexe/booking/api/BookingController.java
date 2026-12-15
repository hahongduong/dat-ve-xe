package vn.datvexe.booking.api;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import vn.datvexe.booking.api.BookingDtos.*;
import vn.datvexe.booking.service.BookingService;
import vn.datvexe.common.web.CurrentUser;
import vn.datvexe.common.web.Headers;

import java.util.List;

@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
public class BookingController {
    private final BookingService service;
    private final vn.datvexe.booking.service.RevenueService revenue;

    /** Header Idempotency-Key (tuy chon): gui lai cung key -> tra ve dung don cu, khong giu ghe them lan nua. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookingView create(CurrentUser user, @Valid @RequestBody CreateBookingRequest r,
                              @RequestHeader(value = Headers.IDEMPOTENCY_KEY, required = false) String key) {
        return service.create(user, r, key);
    }

    @GetMapping("/my")
    public List<BookingView> mine(CurrentUser user) { return service.mine(user); }

    @GetMapping("/{id}")
    public BookingView get(CurrentUser user, @PathVariable long id) { return service.find(user, id); }

    @PostMapping("/{id}/cancel")
    public BookingView cancel(CurrentUser user, @PathVariable long id) { return service.cancel(user, id); }

    /** Doi soat doanh thu (OPERATOR: nha xe minh; ADMIN: toan san). Ngay theo gio Viet Nam. */
    @GetMapping("/reports/revenue")
    public vn.datvexe.booking.service.RevenueService.RevenueReport revenue(CurrentUser user,
            @RequestParam @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate from,
            @RequestParam @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate to) {
        return revenue.report(user, from, to);
    }

    /** So do ghe (cong khai). from/to = chang khach muon di; bo trong = ca tuyen. */
    @GetMapping("/trips/{tripId}/seats")
    public SeatMapView seats(@PathVariable long tripId, @RequestParam(defaultValue = "0") int from,
                             @RequestParam(defaultValue = "0") int to) {
        return service.seatMap(tripId, from, to);
    }
}
