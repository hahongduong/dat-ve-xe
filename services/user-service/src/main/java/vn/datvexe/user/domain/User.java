package vn.datvexe.user.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "users")
@Getter @Setter @NoArgsConstructor
public class User {
    public static final String ACTIVE = "ACTIVE", PENDING = "PENDING", REJECTED = "REJECTED", LOCKED = "LOCKED";

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String email;
    private String passwordHash;
    private String fullName;
    private String phone;
    private String role;
    /** Tai xe: id ho so tai xe ben trip-service. */
    private Long operatorId;
    private String status = ACTIVE;
    private String statusNote;
    private int failedLogins;
    private Instant lockedUntil;
    private Instant lastLoginAt;
    private String registerIp;
    private Instant createdAt = Instant.now();
}
