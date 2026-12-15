package vn.datvexe.payment.api;

import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.util.HtmlUtils;
import org.springframework.web.util.UriComponentsBuilder;
import vn.datvexe.common.web.CurrentUser;
import vn.datvexe.payment.domain.Payment;
import vn.datvexe.payment.service.PaymentService;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {
    private final PaymentService service;

    public record PaymentView(long id, long bookingId, BigDecimal amount, String status, String paymentUrl,
                              String providerTxnId, Instant createdAt) {}

    /** Client lay link thanh toan (ngoai cach nhan qua WebSocket). */
    @GetMapping("/booking/{bookingId}")
    public PaymentView byBooking(CurrentUser user, @PathVariable long bookingId) {
        Payment p = service.byBooking(bookingId, user.id());
        return new PaymentView(p.getId(), p.getBookingId(), p.getAmount(), p.getStatus().name(),
                service.paymentUrl(p), p.getProviderTxnId(), p.getCreatedAt());
    }

    /** IPN server-to-server (cong thanh toan goi). Tra JSON theo kieu VNPay: RspCode/Message. */
    @GetMapping("/callback/ipn")
    public Map<String, String> ipn(@RequestParam Map<String, String> params) {
        var r = service.handleCallback(params);
        return Map.of("RspCode", r.code(), "Message", r.message());
    }

    /** Return URL: trinh duyet khach quay ve sau khi thanh toan. */
    @GetMapping(value = "/callback/return", produces = MediaType.TEXT_HTML_VALUE)
    public String returnUrl(@RequestParam Map<String, String> params) {
        var r = service.handleCallback(params);
        boolean ok = ("00".equals(r.code()) || "02".equals(r.code()));
        String title = !ok ? "Loi xac thuc giao dich" : "00".equals(params.get("result")) ? "Thanh toan thanh cong" : "Thanh toan that bai";
        return page(title, "<p>" + HtmlUtils.htmlEscape(r.message()) + " (ma " + r.code() + ")</p>"
                + "<p>Don dat ve #" + r.bookingId() + ". Ket qua cuoi cung se hien tren trang dat ve qua WebSocket.</p>");
    }

    /** Trang cong thanh toan GIA LAP (thay cho VNPay/MoMo sandbox) de demo khong can tai khoan that. */
    @GetMapping(value = "/mock-gateway/{id}", produces = MediaType.TEXT_HTML_VALUE)
    public String mockGateway(@PathVariable long id) {
        Payment p = service.get(id);
        if (p.isFinal() && p.getStatus() != Payment.Status.CANCELLED) {
            return page("Giao dich da xu ly", "<p>Trang thai: " + p.getStatus() + "</p>");
        }
        return page("Cong thanh toan demo", """
                <p>Don dat ve <b>#%d</b> - So tien <b>%,d d</b></p>
                <a class="btn ok" href="%s">Thanh toan thanh cong</a>
                <a class="btn ko" href="%s">Gia lap that bai</a>
                <p class="note">Link da duoc ky HMAC-SHA512; sua tham so (vd so tien) se bi tu choi.</p>
                """.formatted(p.getBookingId(), p.getAmount().longValue(), link(p, "00"), link(p, "24")));
    }

    private String link(Payment p, String result) {
        var b = UriComponentsBuilder.fromPath("/api/payments/callback/return");
        service.signedCallbackParams(p, result).forEach(b::queryParam);
        return b.build().encode().toUriString();
    }

    private static String page(String title, String body) {
        return """
                <!doctype html><html lang="vi"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>%s</title>
                <style>body{font-family:system-ui;max-width:520px;margin:60px auto;padding:0 16px}
                .btn{display:inline-block;padding:12px 18px;margin:8px 8px 0 0;border-radius:8px;color:#fff;text-decoration:none}
                .ok{background:#16a34a}.ko{background:#dc2626}.note{color:#666;font-size:13px;margin-top:24px}</style>
                </head><body><h2>%s</h2>%s</body></html>""".formatted(title, title, body);
    }
}
