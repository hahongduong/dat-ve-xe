package vn.datvexe.notification.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Entity @Table(name = "notifications") @Getter @Setter
public class Notification {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    private Long userId;
    private String channel;
    private String type;
    private String recipient;
    private String title;
    private String body;
    private String status;
    private String error;
    private Instant createdAt = Instant.now();
}
