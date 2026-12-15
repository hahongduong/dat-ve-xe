package vn.datvexe.ridepool.matching;

import org.junit.jupiter.api.Test;
import vn.datvexe.common.geo.GeoPoint;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static vn.datvexe.ridepool.matching.InsertionHeuristicTest.*;

class BatchMatcherTest {
    final BatchMatcher matcher = new BatchMatcher(HaversineTravelTime.urban(), MatchingConfig.defaults());

    List<RideRequest> cluster(int n) {
        List<RideRequest> rs = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            rs.add(req(i + 1, offset(BEN_THANH, 0.3 * (i % 3), 0.3 * (i / 3)), offset(THU_DUC, -0.3 * (i % 2), 0.2 * (i % 3)), 1));
        }
        return rs;
    }

    @Test
    void tam_khach_cung_tuyen_duoc_ghep_vao_it_xe_hon_nhieu() {
        for (var strategy : BatchMatcher.Strategy.values()) {
            AtomicLong ids = new AtomicLong();
            var res = matcher.match(cluster(8), List.of(), null, T.minusSeconds(900), strategy, ids::incrementAndGet);
            assertThat(res.assignments()).hasSize(8);
            assertThat(res.newRoutes().size()).as(strategy.name()).isLessThanOrEqualTo(3); // xe 4 cho -> toi thieu 2
            assertThat(res.newRoutes()).allMatch(r -> r.requests().values().stream().mapToInt(RideRequest::passengers).sum() <= 4);
        }
    }

    @Test
    void lo_sau_chen_tiep_vao_xe_chua_xuat_phat_cua_lo_truoc() {
        AtomicLong ids = new AtomicLong();
        var first = matcher.match(cluster(1), List.of(), null, T.minusSeconds(900), BatchMatcher.Strategy.GREEDY, ids::incrementAndGet);
        var later = matcher.match(List.of(req(99, offset(BEN_THANH, 0.5, 0.5), THU_DUC, 1)), first.newRoutes(), null,
                T.minusSeconds(600), BatchMatcher.Strategy.GREEDY, ids::incrementAndGet);
        assertThat(later.newRoutes()).isEmpty();
        assertThat(later.assignments().get(99L)).isSameAs(first.newRoutes().get(0));
    }

    @Test
    void doi_xe_that_lay_xe_ranh_gan_nhat_va_het_xe_thi_cho() {
        AtomicLong ids = new AtomicLong();
        GeoPoint far = offset(BEN_THANH, 7, 7);  // ~10 km: van kip neu xuat phat som
        var vehicles = List.of(new Vehicle("XA", far, 4), new Vehicle("GAN", offset(BEN_THANH, 1, 0), 4));
        // 2 khach di nguoc chieu nhau -> can 2 xe
        RideRequest a = req(1, BEN_THANH, THU_DUC, 1);
        RideRequest b = req(2, offset(BEN_THANH, 0.5, 0), offset(BEN_THANH, -8, -6), 1);
        var res = matcher.match(List.of(a, b), List.of(), vehicles, T.minusSeconds(3600), BatchMatcher.Strategy.GREEDY, ids::incrementAndGet);
        assertThat(new HashSet<>(res.newRoutes().stream().map(PoolRoute::vehicleId).toList())).containsExactlyInAnyOrder("GAN", "XA");
        var none = matcher.match(List.of(a), List.of(), List.of(), T, BatchMatcher.Strategy.GREEDY, ids::incrementAndGet);
        assertThat(none.unmatched()).hasSize(1);
        // xe qua xa (60 km) khong kip khung gio 10 phut -> khong ghep, du con xe ranh
        var tooFar = matcher.match(List.of(a), List.of(), List.of(new Vehicle("RAT_XA", offset(BEN_THANH, 45, 45), 4)),
                T.minusSeconds(600), BatchMatcher.Strategy.GREEDY, ids::incrementAndGet);
        assertThat(tooFar.unmatched()).hasSize(1);
    }
}
