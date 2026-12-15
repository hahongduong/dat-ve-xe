package vn.datvexe.ridepool.matching;

import org.junit.jupiter.api.Test;
import vn.datvexe.common.geo.GeoPoint;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class InsertionHeuristicTest {
    static final Instant T = Instant.parse("2027-01-04T07:00:00Z");
    static final GeoPoint BEN_THANH = new GeoPoint(10.7769, 106.7009);
    static final GeoPoint THU_DUC = new GeoPoint(10.8700, 106.8030);
    final TravelTimeModel tt = HaversineTravelTime.urban();
    final MatchingConfig cfg = MatchingConfig.defaults();
    final InsertionHeuristic ins = new InsertionHeuristic(tt, cfg);
    final CandidateFilter filter = new CandidateFilter(cfg);

    static RideRequest req(long id, GeoPoint a, GeoPoint b, int pax) {
        return new RideRequest(id, id, a, b, T, T.plus(Duration.ofMinutes(10)), pax);
    }

    static GeoPoint offset(GeoPoint p, double northKm, double eastKm) {
        return new GeoPoint(p.lat() + northKm / 111.0, p.lng() + eastKm / (111.0 * Math.cos(Math.toRadians(p.lat()))));
    }

    PoolRoute routeWith(RideRequest first) {
        PoolRoute r = new PoolRoute(1, "V1", 4, first.pickup(), T);
        r.apply(first, ins.best(r, first).orElseThrow().schedule());
        return r;
    }

    @Test
    void khach_cach_1km_cung_huong_duoc_chen_va_lo_trinh_chi_dai_them_vai_phut() {
        PoolRoute route = routeWith(req(1, BEN_THANH, THU_DUC, 1));
        RideRequest b = req(2, offset(BEN_THANH, 0.8, 0.6), offset(THU_DUC, -0.5, 0), 1);
        assertThat(filter.worthTrying(route, b)).isTrue();
        var best = ins.best(route, b).orElseThrow();
        assertThat(best.addedMinutes()).isLessThan(8);
        // khach 1 khong bi vong qua gioi han
        double direct = tt.minutes(BEN_THANH, THU_DUC);
        assertThat(best.schedule().rideMinutes().get(1L)).isLessThanOrEqualTo(cfg.maxRideMinutes(direct));
    }

    @Test
    void khach_tien_duong_giua_lo_trinh_nam_trong_hanh_lang() {
        PoolRoute route = routeWith(req(1, BEN_THANH, THU_DUC, 1));
        GeoPoint middle = new GeoPoint((BEN_THANH.lat() + THU_DUC.lat()) / 2, (BEN_THANH.lng() + THU_DUC.lng()) / 2);
        // xe toi khuc giua sau ~25 phut -> khach o giua hen don trong khung 20-35 phut
        RideRequest onTheWay = new RideRequest(2, 2, offset(middle, 0.5, -0.5), THU_DUC,
                T.plus(Duration.ofMinutes(20)), T.plus(Duration.ofMinutes(35)), 1);
        assertThat(filter.worthTrying(route, onTheWay)).isTrue();
        assertThat(ins.best(route, onTheWay)).isPresent();
    }

    @Test
    void khach_di_nguoc_chieu_bi_loai_ngay_tu_buoc_loc() {
        PoolRoute route = routeWith(req(1, BEN_THANH, THU_DUC, 1));
        RideRequest opposite = req(2, offset(BEN_THANH, 0.3, 0), offset(BEN_THANH, -6, -4), 1);
        assertThat(filter.worthTrying(route, opposite)).isFalse();
    }

    @Test
    void xe_day_cho_thi_khong_chen_duoc() {
        PoolRoute route = routeWith(req(1, BEN_THANH, THU_DUC, 3));
        RideRequest two = req(2, offset(BEN_THANH, 0.2, 0.2), THU_DUC, 2);
        assertThat(ins.best(route, two)).isEmpty();
        RideRequest one = req(3, offset(BEN_THANH, 0.2, 0.2), THU_DUC, 1);
        assertThat(ins.best(route, one)).isPresent();
    }

    @Test
    void khung_gio_don_da_qua_thi_khong_chen_duoc() {
        PoolRoute route = routeWith(req(1, BEN_THANH, THU_DUC, 1));
        RideRequest late = new RideRequest(2, 2, offset(THU_DUC, -2, -1), offset(THU_DUC, 1, 1),
                T.minus(Duration.ofMinutes(30)), T.minus(Duration.ofMinutes(20)), 1);
        assertThat(ins.best(route, late)).isEmpty();
    }
}
