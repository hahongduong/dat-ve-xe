package vn.datvexe.tracking.service;

import org.junit.jupiter.api.Test;
import vn.datvexe.common.geo.GeoPoint;
import vn.datvexe.tracking.client.TripClient.StopView;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class RouteProgressTest {
    private static final Instant T = Instant.parse("2027-01-01T00:00:00Z");
    // 3 diem tren cung kinh tuyen, cach nhau ~11.1 km duong chim bay; km duong bo 0 / 15 / 30
    private final List<StopView> stops = List.of(
            new StopView(0, 1, "A", "", 10.0, 106.0, 0, T),
            new StopView(1, 2, "B", "", 10.1, 106.0, 15, T.plusSeconds(1200)),
            new StopView(2, 3, "C", "", 10.2, 106.0, 30, T.plusSeconds(2400)));

    @Test
    void xe_o_giua_doan_dau_thi_da_di_khoang_nua_km_duong_bo_cua_doan() {
        var p = RouteProgress.locate(stops, new GeoPoint(10.05, 106.0));
        assertThat(p.segmentIndex()).isZero();
        assertThat(p.kmTraveled()).isCloseTo(7.5, within(0.2));
        assertThat(p.offRouteKm()).isLessThan(0.01);
    }

    @Test
    void xe_lech_khoi_tuyen_van_chieu_duoc_va_bao_khoang_lech() {
        var p = RouteProgress.locate(stops, new GeoPoint(10.15, 106.01));
        assertThat(p.segmentIndex()).isEqualTo(1);
        assertThat(p.offRouteKm()).isCloseTo(1.09, within(0.05));
    }

    @Test
    void noi_suy_vi_tri_gia_lap_theo_km() {
        GeoPoint[] pos = BusSimulator.positionAt(stops, 22.5);
        assertThat(pos[0].lat()).isCloseTo(10.15, within(1e-6));
    }

    @Test
    void toc_do_ke_hoach_tinh_tu_lich_chay() {
        assertThat(TrackingService.plannedSpeedKmh(stops)).isCloseTo(45.0, within(0.01));
    }
}
