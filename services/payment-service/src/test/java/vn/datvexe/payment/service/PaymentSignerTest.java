package vn.datvexe.payment.service;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class PaymentSignerTest {
    private final PaymentSigner signer = new PaymentSigner("secret");

    @Test
    void chu_ky_dung_thi_xac_minh_duoc_va_khong_phu_thuoc_thu_tu_tham_so() {
        Map<String, String> p = new HashMap<>(Map.of("paymentId", "1", "amount", "176000", "result", "00"));
        p.put("signature", signer.sign(p));
        assertThat(signer.verify(p)).isTrue();
    }

    @Test
    void sua_so_tien_thi_chu_ky_sai() {
        Map<String, String> p = new HashMap<>(Map.of("paymentId", "1", "amount", "176000", "result", "00"));
        p.put("signature", signer.sign(p));
        p.put("amount", "1000");
        assertThat(signer.verify(p)).isFalse();
    }

    @Test
    void thieu_chu_ky_bi_tu_choi() {
        assertThat(signer.verify(Map.of("paymentId", "1"))).isFalse();
    }
}
