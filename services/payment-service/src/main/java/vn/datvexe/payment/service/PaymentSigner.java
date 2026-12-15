package vn.datvexe.payment.service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Ky / xac minh tham so callback bang HMAC-SHA512 tren chuoi "k1=v1&k2=v2..." da sap xep theo key
 * (cung cach VNPay tinh vnp_SecureHash). Chong gia mao callback "thanh toan thanh cong".
 */
public class PaymentSigner {
    private final byte[] secret;

    public PaymentSigner(String secret) { this.secret = secret.getBytes(StandardCharsets.UTF_8); }

    public String sign(Map<String, String> params) {
        String data = new TreeMap<>(params).entrySet().stream()
                .filter(e -> !"signature".equals(e.getKey()))
                .map(e -> e.getKey() + "=" + e.getValue())
                .collect(Collectors.joining("&"));
        try {
            Mac mac = Mac.getInstance("HmacSHA512");
            mac.init(new SecretKeySpec(secret, "HmacSHA512"));
            return HexFormat.of().formatHex(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    /** So sanh thoi gian hang so -> chong timing attack. */
    public boolean verify(Map<String, String> params) {
        String sig = params.get("signature");
        return sig != null && MessageDigest.isEqual(sig.getBytes(StandardCharsets.UTF_8),
                sign(params).getBytes(StandardCharsets.UTF_8));
    }
}
