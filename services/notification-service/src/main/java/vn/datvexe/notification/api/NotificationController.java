package vn.datvexe.notification.api;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.datvexe.common.web.CurrentUser;
import vn.datvexe.notification.domain.Notification;
import vn.datvexe.notification.domain.NotificationRepository;

import java.time.Instant;
import java.util.List;

@RestController
@RequiredArgsConstructor
public class NotificationController {
    private final NotificationRepository repo;

    public record NotificationView(long id, String channel, String type, String title, String status, Instant createdAt) {}

    @GetMapping("/api/notifications/my")
    public List<NotificationView> mine(CurrentUser user) {
        return repo.findByUserIdOrderByCreatedAtDesc(user.id(), PageRequest.of(0, 50)).stream()
                .map((Notification n) -> new NotificationView(n.getId(), n.getChannel(), n.getType(), n.getTitle(), n.getStatus(), n.getCreatedAt()))
                .toList();
    }
}
