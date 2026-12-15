package vn.datvexe.booking.inventory;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SegmentMaskTest {

    @Test
    void mask_bat_dung_cac_chang_tu_diem_len_toi_truoc_diem_xuong() {
        assertThat(SegmentMask.of(0, 2)).isEqualTo(0b0011);  // SG -> Bao Loc
        assertThat(SegmentMask.of(2, 4)).isEqualTo(0b1100);  // Bao Loc -> Da Lat
        assertThat(SegmentMask.of(1, 3)).isEqualTo(0b0110);  // Dau Giay -> Duc Trong
        assertThat(SegmentMask.of(0, 31)).isEqualTo(0x7FFFFFFFL);
    }

    @Test
    void hai_chang_noi_tiep_khong_giao_nhau_nen_ban_duoc_cung_mot_ghe() {
        assertThat(SegmentMask.overlaps(SegmentMask.of(0, 2), SegmentMask.of(2, 4))).isFalse();
        assertThat(SegmentMask.overlaps(SegmentMask.of(0, 2), SegmentMask.of(1, 3))).isTrue();
    }

    @Test
    void chang_khong_hop_le_bi_tu_choi() {
        assertThatThrownBy(() -> SegmentMask.of(2, 2)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> SegmentMask.of(3, 1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> SegmentMask.of(0, 32)).isInstanceOf(IllegalArgumentException.class);
    }
}
