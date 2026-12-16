package vn.datvexe.booking.api;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vn.datvexe.booking.api.BookingDtos.*;
import vn.datvexe.booking.service.BookingService;
import vn.datvexe.booking.service.RevenueService;
import vn.datvexe.common.export.Xlsx;
import vn.datvexe.common.web.CurrentUser;
import vn.datvexe.common.web.Headers;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
public class BookingController {
    private final BookingService service;
    private final RevenueService revenue;

    /** Header Idempotency-Key (tuy chon): gui lai cung key -> tra ve dung don cu. IP lay tu header gateway gan (khong tin client). */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookingView create(CurrentUser user, @Valid @RequestBody CreateBookingRequest r,
                              @RequestHeader(value = Headers.IDEMPOTENCY_KEY, required = false) String key, HttpServletRequest http) {
        return service.create(user, r, key, http.getHeader(Headers.CLIENT_IP));
    }

    @GetMapping("/my")
    public List<BookingView> mine(CurrentUser user) { return service.mine(user); }

    @GetMapping("/{id}")
    public BookingView get(CurrentUser user, @PathVariable long id) { return service.find(user, id); }

    @PostMapping("/{id}/cancel")
    public BookingView cancel(CurrentUser user, @PathVariable long id) { return service.cancel(user, id); }

    /** So do ghe (cong khai). */
    @GetMapping("/trips/{tripId}/seats")
    public SeatMapView seats(@PathVariable long tripId) { return service.seatMap(tripId); }

    /** So cho trong cua nhieu chuyen (cong khai) - trang ket qua tim kiem. */
    @GetMapping("/availability")
    public Availability availability(@RequestParam List<Long> tripIds) { return service.availability(tripIds); }

    /** Thu nhap tai xe (DRIVER: cua minh; ADMIN: toan san). Theo ngay chay, gio Viet Nam. */
    @GetMapping("/reports/revenue")
    public RevenueService.RevenueReport revenue(CurrentUser user, @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                                @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return revenue.report(user, from, to);
    }

    /** File Excel: tong hop + chi tiet tung ve. */
    @GetMapping("/reports/revenue/export")
    public ResponseEntity<byte[]> export(CurrentUser user, @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                         @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, Xlsx.disposition("doanh-thu-" + from + "_" + to + ".xlsx"))
                .header(HttpHeaders.CONTENT_TYPE, Xlsx.CONTENT_TYPE).body(revenue.export(user, from, to));
    }
}
