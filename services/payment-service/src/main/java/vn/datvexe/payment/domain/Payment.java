package vn.datvexe.payment.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

@Entity @Table(name = "payments") @Getter @Setter
public class Payment {
    public enum Status { PENDING, SUCCEEDED, FAILED, REFUNDED, CANCELLED }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    private Long bookingId;
    private Long userId;
    private BigDecimal amount;
    @Enumerated(EnumType.STRING) private Status status;
    private String providerTxnId;
    private String failureReason;
    private BigDecimal refundedAmount;
    private Instant createdAt = Instant.now();
    private Instant updatedAt = Instant.now();
    @Version private long version;

    @PreUpdate void touch() { updatedAt = Instant.now(); }

    public boolean isFinal() { return status != Status.PENDING; }
}
