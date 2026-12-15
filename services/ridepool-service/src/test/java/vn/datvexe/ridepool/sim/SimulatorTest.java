package vn.datvexe.ridepool.sim;

import org.junit.jupiter.api.Test;
import vn.datvexe.ridepool.matching.BatchMatcher;
import vn.datvexe.ridepool.matching.HaversineTravelTime;
import vn.datvexe.ridepool.matching.MatchingConfig;

import static org.assertj.core.api.Assertions.assertThat;

class SimulatorTest {
    final Simulator sim = new Simulator(HaversineTravelTime.urban(), MatchingConfig.defaults());

    @Test
    void ghep_xe_giam_so_xe_va_km_ma_khong_vuot_gioi_han_di_vong() {
        var r = sim.run(new Simulator.Params(400, 60, 30, BatchMatcher.Strategy.GREEDY, 42)).metrics();
        assertThat(r.unmatched()).isZero();
        assertThat(r.vehiclesUsed()).isLessThan(r.requests());
        assertThat(r.kmSavedPct()).isPositive();
        assertThat(r.avgRequestsPerVehicle()).isGreaterThan(1.0);
        // gioi han: (1+0.4) x di thang + 5 phut -> trung binh phai thap hon han 40% + phan dem
        assertThat(r.avgDetourPct()).isLessThan(60);
    }

    @Test
    void cung_seed_cho_cung_ket_qua() {
        var p = new Simulator.Params(150, 30, 30, BatchMatcher.Strategy.HUNGARIAN, 7);
        assertThat(sim.run(p).metrics().vehiclesUsed()).isEqualTo(sim.run(p).metrics().vehiclesUsed());
    }
}
