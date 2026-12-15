package vn.datvexe.trip.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.datvexe.common.web.ApiException;
import vn.datvexe.trip.api.TripDtos.*;
import vn.datvexe.trip.domain.Repositories.RouteRepo;
import vn.datvexe.trip.domain.Repositories.StopRepo;
import vn.datvexe.trip.domain.Repositories.TripRepo;
import vn.datvexe.trip.domain.Route;
import vn.datvexe.trip.domain.RouteStop;
import vn.datvexe.trip.domain.Stop;
import vn.datvexe.trip.domain.Trip;

import java.time.*;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TripQueryService {
    private final TripRepo trips;
    private final RouteRepo routes;
    private final StopRepo stops;
    private final PricingService pricing;
    private final vn.datvexe.trip.domain.Repositories.OperatorRepo operators;

    @Value("${app.timezone:Asia/Ho_Chi_Minh}") private String timezone;

    /**
     * Tim chuyen theo tinh/thanh hoac theo stopId. Mot chuyen SG-DL se xuat hien khi tim "Dong Nai -> Lam Dong"
     * vi khach co the len o Dau Giay, xuong o Bao Loc (ban ve theo chang).
     */
    public List<TripSearchResult> search(String fromProvince, String toProvince, Long fromStopId, Long toStopId, LocalDate date) {
        List<Long> fromIds = fromStopId != null ? List.of(fromStopId) : stopIds(fromProvince);
        List<Long> toIds = toStopId != null ? List.of(toStopId) : stopIds(toProvince);
        if (fromIds.isEmpty() || toIds.isEmpty()) return List.of();

        List<Route> candidates = routes.findRoutesServing(fromIds, toIds);
        if (candidates.isEmpty()) return List.of();

        ZoneId zone = ZoneId.of(timezone);
        // Chuyen co the khoi hanh tu hom truoc nhung toi diem len trong ngay -> mo rong cua so 1 ngay ve truoc
        Instant from = date.minusDays(1).atStartOfDay(zone).toInstant();
        Instant to = date.plusDays(1).atStartOfDay(zone).toInstant();

        List<TripSearchResult> out = new ArrayList<>();
        for (Trip t : trips.findForSearch(candidates.stream().map(Route::getId).toList(), from, to)) {
            Route r = t.getRoute();
            RouteStop a = firstMatch(r, fromIds, -1);
            if (a == null) continue;
            RouteStop b = firstMatch(r, toIds, a.getStopOrder());
            if (b == null) continue;
            Instant boardAt = t.timeAt(a.getStopOrder());
            if (!LocalDate.ofInstant(boardAt, zone).equals(date) || boardAt.isBefore(Instant.now())) continue;
            var q = pricing.quote(r, a.getStopOrder(), b.getStopOrder(), date, commissionOf(r.getOperatorId()));
            out.add(new TripSearchResult(t.getId(), r.getId(), r.getName(), t.getOperatorId(), t.getBus().getType(),
                    t.getSeatCount(), a.getStopOrder(), a.getStop().getName(), boardAt,
                    b.getStopOrder(), b.getStop().getName(), t.timeAt(b.getStopOrder()), q.km(), q.pricePerSeat(),
                    q.serviceFeePerSeat(), q.totalPerSeat()));
        }
        out.sort(Comparator.comparing(TripSearchResult::boardAt));
        return out;
    }

    public TripDetail detail(long tripId) {
        Trip t = get(tripId);
        List<StopView> sv = t.getRoute().getStops().stream().map(rs -> new StopView(rs.getStopOrder(),
                rs.getStop().getId(), rs.getStop().getName(), rs.getStop().getProvince(),
                rs.getStop().getLat(), rs.getStop().getLng(), rs.getKmFromStart(), t.timeAt(rs.getStopOrder()))).toList();
        return new TripDetail(t.getId(), t.getRoute().getId(), t.getRoute().getName(), t.getOperatorId(),
                t.getBus().getPlate(), t.getBus().getType(), t.getSeatCount(), t.getDepartureTime(), t.getStatus(), sv);
    }

    public QuoteView quote(long tripId, int fromStop, int toStop) {
        Trip t = get(tripId);
        if (fromStop < 0 || toStop >= t.getStopCount() || fromStop >= toStop) {
            throw ApiException.badRequest("INVALID_SEGMENT", "Chang khong hop le");
        }
        LocalDate d = LocalDate.ofInstant(t.timeAt(fromStop), ZoneId.of(timezone));
        var q = pricing.quote(t.getRoute(), fromStop, toStop, d, commissionOf(t.getOperatorId()));
        return new QuoteView(tripId, fromStop, toStop, q.km(), q.basePrice(), q.multiplier(), q.pricePerSeat(),
                q.reasons(), t.getStatus(), t.timeAt(fromStop), t.getOperatorId(), q.serviceFeePerSeat(),
                q.totalPerSeat(), q.commissionRate());
    }

    private java.math.BigDecimal commissionOf(Long operatorId) {
        return operators.findById(operatorId).map(vn.datvexe.trip.domain.Operator::getCommissionRate)
                .orElse(java.math.BigDecimal.ZERO);
    }

    Trip get(long id) { return trips.findById(id).orElseThrow(() -> ApiException.notFound("Chuyen xe")); }

    private List<Long> stopIds(String province) {
        if (province == null || province.isBlank()) return List.of();
        return stops.findByProvinceIgnoreCase(province.trim()).stream().map(Stop::getId).toList();
    }

    private static RouteStop firstMatch(Route r, List<Long> ids, int afterOrder) {
        return r.getStops().stream()
                .filter(rs -> rs.getStopOrder() > afterOrder && ids.contains(rs.getStop().getId()))
                .findFirst().orElse(null);
    }
}
