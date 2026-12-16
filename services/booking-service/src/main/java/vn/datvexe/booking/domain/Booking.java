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
    public static final String CASH = "CASH", ONLINE = "ONLINE";
    public static final String WAITING = "WAITING", PICKED_UP = "PICKED_UP", DROPPED_OFF = "DROPPED_OFF", NO_SHOW = "NO_SHOW";

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    private Long userId;
    private String userEmail;
    private Long tripId;
    private int fromStop;
    private int toStop;
    private long segmentMask;
    private BigDecimal amount;          // khach tra = ticketAmount + serviceFee
    /** Id ho so tai xe chay chuyen. */
    private Long operatorId;
    private BigDecimal ticketAmount;    // tien xe (gia ghe / bao xe + phu thu)
    private BigDecimal serviceFee;      // phi dich vu nen tang
    private BigDecimal commissionRate;
    private BigDecimal commissionAmount; // hoa hong nen tang thu tu tai xe
    private BigDecimal operatorPayout;  // tai xe thuc nhan
    private BigDecimal refundAmount;
    @Enumerated(EnumType.STRING) private BookingStatus status;
    private String holdId;
    private Instant holdExpiresAt;
    private String ticketCode;
    /** Tai xe don khach len xe (null = chua). */
    private Instant boardedAt;
    private String cancelReason;
    private String idempotencyKey;

    // ---- xe ghep ----
    private String routeName;
    private Instant departureTime;
    private int passengers = 1;
    private boolean wholeCar;
    private String paymentMethod = ONLINE;
    private boolean cashCollected;
    private BigDecimal surcharge = BigDecimal.ZERO;
    private Long pickupAreaId;
    private String pickupAreaName;
    private String pickupAddress;
    private Long dropoffAreaId;
    private String dropoffAreaName;
    private String dropoffAddress;
    private String contactName;
    private String contactPhone;
    private String note;
    private String rideStatus = WAITING;
    private String clientIp;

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

    public boolean isCash() { return CASH.equals(paymentMethod); }
}
