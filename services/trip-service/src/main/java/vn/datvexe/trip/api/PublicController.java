package vn.datvexe.trip.api;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import vn.datvexe.common.fleet.LicenseRules;
import vn.datvexe.common.fleet.VehicleType;
import vn.datvexe.common.web.CurrentUser;
import vn.datvexe.common.web.Headers;
import vn.datvexe.trip.api.Dtos.*;
import vn.datvexe.trip.domain.Repositories.AreaRepo;
import vn.datvexe.trip.service.RideRequestService;
import vn.datvexe.trip.service.SearchService;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.List;

/** API cho khach (tim chuyen cong khai; dat xe theo yeu cau can dang nhap). */
@RestController
@RequiredArgsConstructor
public class PublicController {
    private final SearchService search;
    private final RideRequestService rides;
    private final AreaRepo areas;

    public static final List<Option> AMENITIES = List.of(
            new Option("dieu_hoa", "Điều hòa", 0, null), new Option("wifi", "Wifi", 0, null),
            new Option("nuoc", "Nước uống", 0, null), new Option("sac", "Sạc điện thoại", 0, null),
            new Option("cop_rong", "Cốp rộng", 0, null), new Option("thu_cung", "Nhận thú cưng", 0, null),
            new Option("hang_hoa", "Nhận gửi hàng", 0, null), new Option("ghe_tre_em", "Ghế trẻ em", 0, null));

    @GetMapping("/api/meta")
    public MetaView meta() {
        return new MetaView(
                Arrays.stream(VehicleType.values()).map(t -> new Option(t.name(), t.label, t.seats, "GPLX tối thiểu " + LicenseRules.requiredClass(t.seats))).toList(),
                LicenseRules.LABEL.entrySet().stream().map(e -> new Option(e.getKey(), e.getValue(), LicenseRules.MAX_PASSENGERS.get(e.getKey()), null)).toList(),
                AMENITIES,
                areas.findByActiveTrueOrderByProvinceAscIdAsc().stream().map(a -> a.getProvince()).distinct().toList());
    }

    @GetMapping("/api/areas")
    public List<AreaView> areas() { return areas.findByActiveTrueOrderByProvinceAscIdAsc().stream().map(Dtos::view).toList(); }

    @GetMapping("/api/trips/search")
    public List<TripView> search(@RequestParam(required = false) String pickupProvince, @RequestParam(required = false) Long pickupAreaId,
                                 @RequestParam(required = false) String dropoffProvince, @RequestParam(required = false) Long dropoffAreaId,
                                 @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                 @RequestParam(required = false) @DateTimeFormat(pattern = "HH:mm") LocalTime time) {
        return search.search(pickupProvince, pickupAreaId, dropoffProvince, dropoffAreaId, date, time);
    }

    /** Chi tiet chuyen. Dung boi client, booking-service va tracking-service (Feign). */
    @GetMapping("/api/trips/{id}")
    public TripView detail(@PathVariable long id) { return search.detail(id); }

    /** Bao gia (booking-service goi khi tao don). */
    @GetMapping("/api/trips/{id}/quote")
    public QuoteView quote(@PathVariable long id, @RequestParam long pickupAreaId, @RequestParam long dropoffAreaId,
                           @RequestParam(defaultValue = "1") int seats, @RequestParam(defaultValue = "false") boolean wholeCar) {
        return search.quote(id, pickupAreaId, dropoffAreaId, seats, wholeCar);
    }

    // ---------------- dat xe theo yeu cau ----------------
    @GetMapping("/api/ride-requests/estimate")
    public Estimate estimate(@RequestParam long pickupAreaId, @RequestParam long dropoffAreaId,
                             @RequestParam(defaultValue = "1") int passengers, @RequestParam(defaultValue = "false") boolean privateCar,
                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return rides.estimate(pickupAreaId, dropoffAreaId, passengers, privateCar, date);
    }

    @PostMapping("/api/ride-requests") @ResponseStatus(HttpStatus.CREATED)
    public RideRequestView createRequest(CurrentUser u, @Valid @RequestBody RideRequestInput in, HttpServletRequest http) {
        return rides.create(u, in, http.getHeader(Headers.CLIENT_IP));
    }

    @GetMapping("/api/ride-requests/my")
    public List<RideRequestView> myRequests(CurrentUser u) { return rides.mine(u); }

    @GetMapping("/api/ride-requests/{id}")
    public RideRequestView request(CurrentUser u, @PathVariable long id) { return rides.get(u, id); }

    @PostMapping("/api/ride-requests/{id}/cancel")
    public RideRequestView cancelRequest(CurrentUser u, @PathVariable long id) { return rides.cancelByCustomer(u, id); }
}
