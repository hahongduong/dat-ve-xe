package vn.datvexe.ridepool.matching;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class HungarianTest {
    private static final double X = Hungarian.INF;

    @Test
    void tim_phan_cong_tong_chi_phi_nho_nhat_ma_greedy_bo_lo() {
        // Greedy chon (0,0)=1 truoc -> buoc hang 1 lay (1,1)=100 -> tong 101.
        // Toi uu: (0,1)=2 + (1,0)=3 = 5.
        double[][] c = {{1, 2}, {3, 100}};
        assertThat(Hungarian.solve(c)).containsExactly(1, 0);
    }

    @Test
    void ma_tran_chu_nhat_va_o_khong_ghep_duoc() {
        double[][] c = {{X, 4, 1}, {2, X, X}};
        assertThat(Hungarian.solve(c)).containsExactly(2, 0);
        double[][] tall = {{5}, {1}, {X}};
        assertThat(Hungarian.solve(tall)).containsExactly(-1, 0, -1);
    }

    @Test
    void hang_khong_co_cot_kha_thi_thi_tra_ve_am_mot() {
        double[][] c = {{X, X}, {1, X}};
        assertThat(Hungarian.solve(c)).containsExactly(-1, 0);
    }
}
