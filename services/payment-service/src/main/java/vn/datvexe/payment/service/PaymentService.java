package vn.datvexe.payment.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import vn.datvexe.common.event.Events;
import vn.datvexe.common.event.Topics;
import vn.datvexe.common.web.ApiException;
import vn.datvexe.outbox.OutboxWriter;
import vn.datvexe.payment.domain.Payment;
import vn.datvexe.payment.domain.PaymentRepository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {
    public static final String RESULT_SUCCESS = "00";

    private final PaymentRepository payments;
    private final OutboxWriter outbox;
    private final PaymentSigner signer;

    @Value("${app.payment.public-url}") private String publicUrl;

    /** Saga buoc 2: nhan BookingCreated -> tao giao dich + link thanh toan. Idempotent theo bookingId. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void onBookingCreated(Events.BookingCreated e) {
        if (payments.existsByBookingId(e.bookingId())) return;
        Payment p = new Payment();
        p.setBookingId(e.bookingId());
        p.setUserId(e.userId());
        p.setAmount(e.amount());
        p.setStatus(Payment.Status.PENDING);
        payments.save(p);
        outbox.append(Topics.PAYMENT_INITIATED, e.bookingId(), new Events.PaymentInitiated(Events.newId(), Instant.now(),
                p.getId(), e.bookingId(), e.userId(), e.amount(), paymentUrl(p)));
    }

    /** Huy don: chua tra tien -> huy giao dich; da tra va booking yeu cau -> hoan tien. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void onBookingCancelled(Events.BookingCancelled e) {
        payments.findByBookingId(e.bookingId()).ifPresent(p -> {
            if (p.getStatus() == Payment.Status.PENDING) {
                p.setStatus(Payment.Status.CANCELLED);
                p.setFailureReason(e.reason());
            } else if (p.getStatus() == Payment.Status.SUCCEEDED && e.refundRequired()) {
                // Thuc te: goi API hoan tien cua cong thanh toan. O day gia lap thanh cong ngay.
                BigDecimal refund = e.refundAmount() == null ? p.getAmount() : e.refundAmount().min(p.getAmount());
                p.setStatus(Payment.Status.REFUNDED);
                p.setRefundedAmount(refund);
                outbox.append(Topics.PAYMENT_REFUNDED, p.getBookingId(), new Events.PaymentRefunded(Events.newId(),
                        Instant.now(), p.getId(), p.getBookingId(), refund));
                log.info("Hoan tien {}d / {}d cho don {}", refund, p.getAmount(), p.getBookingId());
            }
        });
    }

    public record CallbackResult(String code, String message, long bookingId) {}

    /**
     * IPN/callback tu cong thanh toan. Thu tu kiem tra giong VNPay IPN:
     * chu ky -> ton tai -> so tien -> da xu ly chua (idempotent) -> cap nhat.
     */
    @Transactional
    public CallbackResult handleCallback(Map<String, String> params) {
        if (!signer.verify(params)) return new CallbackResult("97", "Sai chu ky", 0);
        long id = Long.parseLong(params.get("paymentId"));
        Payment p = payments.findById(id).orElse(null);
        if (p == null) return new CallbackResult("01", "Khong tim thay giao dich", 0);
        if (new BigDecimal(params.get("amount")).compareTo(p.getAmount()) != 0) {
            return new CallbackResult("04", "Sai so tien", p.getBookingId());
        }
        // Don da bi huy (vd het 10 phut) nhung khach van tra tien thanh cong -> van ghi nhan,
        // booking-service se quyet dinh: ghe con trong thi xac nhan, mat ghe thi hoan tien.
        boolean latePayment = p.getStatus() == Payment.Status.CANCELLED && RESULT_SUCCESS.equals(params.get("result"));
        if (p.isFinal() && !latePayment) return new CallbackResult("02", "Giao dich da duoc xu ly truoc do", p.getBookingId());

        if (RESULT_SUCCESS.equals(params.get("result"))) {
            p.setStatus(Payment.Status.SUCCEEDED);
            p.setProviderTxnId(params.get("txnId"));
            outbox.append(Topics.PAYMENT_SUCCEEDED, p.getBookingId(), new Events.PaymentSucceeded(Events.newId(),
                    Instant.now(), p.getId(), p.getBookingId(), p.getAmount(), p.getProviderTxnId()));
        } else {
            p.setStatus(Payment.Status.FAILED);
            p.setFailureReason("PROVIDER_" + params.get("result"));
            outbox.append(Topics.PAYMENT_FAILED, p.getBookingId(), new Events.PaymentFailed(Events.newId(),
                    Instant.now(), p.getId(), p.getBookingId(), p.getFailureReason()));
        }
        return new CallbackResult("00", "Xac nhan thanh cong", p.getBookingId());
    }

    public Payment byBooking(long bookingId, long userId) {
        return payments.findByBookingId(bookingId).filter(p -> p.getUserId() == userId)
                .orElseThrow(() -> ApiException.notFound("Giao dich"));
    }

    public Payment get(long id) { return payments.findById(id).orElseThrow(() -> ApiException.notFound("Giao dich")); }

    public String paymentUrl(Payment p) { return publicUrl + "/api/payments/mock-gateway/" + p.getId(); }

    /** Tham so callback da ky - mock gateway dung de tao nut "Thanh toan"/"Huy". */
    public Map<String, String> signedCallbackParams(Payment p, String result) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("paymentId", String.valueOf(p.getId()));
        m.put("amount", p.getAmount().toPlainString());
        m.put("result", result);
        m.put("txnId", "MOCK" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        m.put("signature", signer.sign(m));
        return m;
    }
}
