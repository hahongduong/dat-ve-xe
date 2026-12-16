package vn.datvexe.trip.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.datvexe.common.web.ApiException;
import vn.datvexe.trip.api.Dtos;
import vn.datvexe.trip.api.Dtos.*;
import vn.datvexe.trip.domain.Model.*;
import vn.datvexe.trip.domain.Repositories.*;

import java.math.BigDecimal;
import java.time.*;
import java.util.Comparator;
import java.util.List;

/** Phia khach: tim chuyen tai xe da xac nhan chay, xem chi tiet, bao gia. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SearchService {
    static final ZoneId VN = ZoneId.of("Asia/Ho_Chi_Minh");
    private final TripRepo trips;
    private final AreaRepo areas;
    private final PricingService pricing;

    /**
     * Tim chuyen: tinh don -> tinh tra trong ngay. Neu chon khu vuc thi chi lay chuyen co don / tra o khu vuc do.
     * time (HH:mm, tuy chon): bo chuyen xuat phat som hon 1 tieng so voi gio khach muon, xep chuyen gan gio nhat len dau.
     * So ghe con trong do booking-service tra (GET /api/bookings/availability) - client ghep 2 ket qua.
     */
    public List<TripView> search(String pickupProvince, Long pickupAreaId, String dropoffProvince, Long dropoffAreaId,
                                 LocalDate date, LocalTime time) {
        if (pickupAreaId != null) pickupProvince = area(pickupAreaId).getProvince();
        if (dropoffAreaId != null) dropoffProvince = area(dropoffAreaId).getProvince();
        if (pickupProvince == null || dropoffProvince == null) throw ApiException.badRequest("MISSING_PLACE", "Chọn nơi đón và nơi đến");
        Instant from = date.atStartOfDay(VN).toInstant(), to = date.plusDays(1).atStartOfDay(VN).toInstant();
        Instant notBefore = Instant.now().plus(Duration.ofMinutes(10));
        if (time != null) {
            Instant t = date.atTime(time).atZone(VN).toInstant().minus(Duration.ofHours(1));
            if (t.isAfter(notBefore)) notBefore = t;
        }
        Instant nb = notBefore;
        Instant wanted = time == null ? null : date.atTime(time).atZone(VN).toInstant();
        return trips.searchable(pickupProvince, dropoffProvince, from, to).stream()
                .filter(t -> !t.getDepartureTime().isBefore(nb))
                .filter(t -> pickupAreaId == null || serves(t.getRoute(), pickupAreaId, RouteArea.PICKUP))
                .filter(t -> dropoffAreaId == null || serves(t.getRoute(), dropoffAreaId, RouteArea.DROPOFF))
                .sorted(wanted == null ? Comparator.comparing(Trip::getDepartureTime)
                        : Comparator.comparingLong(t -> Math.abs(Duration.between(wanted, t.getDepartureTime()).toMinutes())))
                .map(Dtos::view).toList();
    }

    private static boolean serves(Route r, long areaId, String side) {
        return r.getAreas().stream().anyMatch(a -> a.getSide().equals(side) && a.getArea().getId() == areaId);
    }

    public TripView detail(long id) { return Dtos.view(get(id)); }

    /** Bao gia cho booking-service (Feign) luc tao don: gia luon tinh lai o server, khong tin so client gui. */
    public QuoteView quote(long tripId, long pickupAreaId, long dropoffAreaId, int seats, boolean wholeCar) {
        Trip t = get(tripId);
        Route r = t.getRoute();
        RouteArea pick = r.side(RouteArea.PICKUP).stream().filter(a -> a.getArea().getId() == pickupAreaId).findFirst()
                .orElseThrow(() -> ApiException.badRequest("AREA_NOT_SERVED", "Chuyến không đón ở khu vực này"));
        RouteArea drop = r.side(RouteArea.DROPOFF).stream().filter(a -> a.getArea().getId() == dropoffAreaId).findFirst()
                .orElseThrow(() -> ApiException.badRequest("AREA_NOT_SERVED", "Chuyến không trả ở khu vực này"));
        if (wholeCar && t.getWholeCarPrice() == null) throw ApiException.badRequest("NO_WHOLE_CAR", "Tài xế không nhận bao xe chuyến này");
        if (!wholeCar && (seats < 1 || seats > t.getSeatCount())) throw ApiException.badRequest("INVALID_SEATS", "Số ghế không hợp lệ");
        int n = wholeCar ? t.getSeatCount() : seats;
        LocalDate day = LocalDate.ofInstant(t.getDepartureTime(), VN);
        var p = pricing.price(t.getSeatPrice(), t.getWholeCarPrice() == null ? BigDecimal.ZERO : t.getWholeCarPrice(), n, wholeCar,
                pick.getSurcharge(), drop.getSurcharge(), day);
        BigDecimal perSeat = p.ticketAmount().divide(BigDecimal.valueOf(n), 0, java.math.RoundingMode.HALF_UP);
        return new QuoteView(t.getId(), 0, 1, r.getDistanceKm(), t.getSeatPrice(), p.multiplier(), perSeat, p.reasons(),
                t.getStatus(), t.getDepartureTime(), t.getDriver().getId(), BigDecimal.ZERO, perSeat,
                t.getDriver().getCommissionRate(), n, wholeCar, p.surcharge(), p.ticketAmount(), p.serviceFee(),
                t.getSeatCount(), r.name() + " · " + t.getVehicle().getPlate(), pick.getArea().getId(), pick.getArea().getName(),
                drop.getArea().getId(), drop.getArea().getName());
    }

    Trip get(long id) { return trips.findById(id).orElseThrow(() -> ApiException.notFound("Chuyến xe")); }

    Area area(long id) { return areas.findById(id).orElseThrow(() -> ApiException.notFound("Khu vực")); }
}
