package vn.datvexe.booking.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity @Table(name = "bookings") @Getter @Setter
public class Booking {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    private Long userId;
    private String userEmail;
    private Long tripId;
    private int fromStop;
    private int toStop;
    private long segmentMask;
    private BigDecimal amount;          // khach tra = ticketAmount + serviceFee
    private Long operatorId;
    private BigDecimal ticketAmount;    // gia ve (thuoc nha xe)
    private BigDecimal serviceFee;      // phi dich vu nen tang
    private BigDecimal commissionRate;
    private BigDecimal commissionAmount; // hoa hong nen tang thu tu nha xe
    private BigDecimal operatorPayout;  // tien doi soat tra nha xe
    private BigDecimal refundAmount;
    @Enumerated(EnumType.STRING) private BookingStatus status;
    private String holdId;
    private Instant holdExpiresAt;
    private String ticketCode;
    /** Tai xe soat ve luc khach len xe (null = chua len). */
    private Instant boardedAt;
    private String cancelReason;
    private String idempotencyKey;
    private Instant createdAt = Instant.now();
    private Instant updatedAt = Instant.now();
    /** Optimistic lock: 2 su kien (vd thanh toan OK va job het han) cung sua 1 don -> 1 ben that bai va thu lai. */
    @Version private long version;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "booking_seats", joinColumns = @JoinColumn(name = "booking_id"))
    @Column(name = "seat_no")
    @OrderBy
    private List<Integer> seatNos = new ArrayList<>();

    @PreUpdate void touch() { updatedAt = Instant.now(); }
}
