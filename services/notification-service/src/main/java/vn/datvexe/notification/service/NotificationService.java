package vn.datvexe.notification.service;

import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;
import vn.datvexe.common.event.Events;
import vn.datvexe.notification.domain.Notification;
import vn.datvexe.notification.domain.NotificationRepository;

import java.text.NumberFormat;
import java.util.Locale;

/**
 * Gui email + luu lich su. Loi gui mail KHONG lam hong luong chinh (ve van da xac nhan):
 * ghi status FAILED de co the gui lai sau.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {
    private final JavaMailSender mail;
    private final NotificationRepository repo;
    private final QrCodeGenerator qr;

    @Value("${app.mail-from}") private String from;

    public void ticketIssued(Events.BookingConfirmed e) {
        String title = "Ve xe cua ban - " + e.ticketCode();
        String html = """
                <h2>Dat ve thanh cong!</h2>
                <p>Ma ve: <b style="font-size:20px">%s</b></p>
                <p>Chuyen #%d - Ghe %s - Tu diem dung %d toi %d</p>
                <p>Tong tien: <b>%s d</b></p>
                <p>Dua ma QR nay cho phu xe khi len xe:</p>
                <img src="cid:qr" width="220" height="220" alt="QR ve"/>
                """.formatted(e.ticketCode(), e.tripId(), e.seatNos(), e.fromStop(), e.toStop(), money(e.amount()));
        send(e.userId(), e.userEmail(), "TICKET_ISSUED", title, html, qr.png(e.ticketCode(), 300));
    }

    public void bookingCancelled(Events.BookingCancelled e) {
        String reason = switch (e.reason() == null ? "" : e.reason()) {
            case "HOLD_EXPIRED" -> "Qua 10 phut chua thanh toan nen ghe da duoc nha.";
            case "PAYMENT_FAILED" -> "Thanh toan khong thanh cong.";
            case "SEAT_LOST_AFTER_EXPIRY" -> "Ban thanh toan sau khi het thoi gian giu ghe va ghe da co nguoi khac mua.";
            case "USER_CANCELLED" -> "Ban da huy ve.";
            case "TRIP_CANCELLED" -> "Nha xe da huy chuyen xe nay. Chung toi xin loi vi su bat tien.";
            default -> HtmlUtils.htmlEscape(String.valueOf(e.reason()));
        };
        String html = "<h2>Don #" + e.bookingId() + " da bi huy</h2><p>" + reason + "</p>"
                + (e.refundRequired() ? "<p>So tien <b>" + money(e.refundAmount()) + " d</b> se duoc hoan ve tai khoan thanh toan cua ban"
                + ("USER_CANCELLED".equals(e.reason()) ? " (phi dich vu khong hoan lai)." : ".") + "</p>" : "");
        send(e.userId(), e.userEmail(), "BOOKING_CANCELLED", "Don dat ve #" + e.bookingId() + " da huy", html, null);
    }

    public void inApp(long userId, String type, String title, String body) {
        Notification n = base(userId, "IN_APP", type, null, title, body);
        n.setStatus("SENT");
        repo.save(n);
    }

    private void send(Long userId, String to, String type, String title, String html, byte[] qrPng) {
        Notification n = base(userId, "EMAIL", type, to, title, html);
        try {
            if (to == null || to.isBlank()) throw new IllegalArgumentException("Khong co email nguoi nhan");
            MimeMessage m = mail.createMimeMessage();
            MimeMessageHelper h = new MimeMessageHelper(m, true, "UTF-8");
            h.setFrom(from);
            h.setTo(to);
            h.setSubject(title);
            h.setText(html, true);
            if (qrPng != null) h.addInline("qr", new ByteArrayResource(qrPng), "image/png");
            mail.send(m);
            n.setStatus("SENT");
        } catch (Exception ex) {
            log.warn("Gui email {} toi {} that bai: {}", type, to, ex.getMessage());
            n.setStatus("FAILED");
            n.setError(String.valueOf(ex.getMessage()).substring(0, Math.min(500, String.valueOf(ex.getMessage()).length())));
        }
        repo.save(n);
    }

    private static Notification base(Long userId, String channel, String type, String to, String title, String body) {
        Notification n = new Notification();
        n.setUserId(userId); n.setChannel(channel); n.setType(type); n.setRecipient(to); n.setTitle(title); n.setBody(body);
        return n;
    }

    private static String money(java.math.BigDecimal v) {
        return NumberFormat.getInstance(Locale.forLanguageTag("vi-VN")).format(v);
    }
}
