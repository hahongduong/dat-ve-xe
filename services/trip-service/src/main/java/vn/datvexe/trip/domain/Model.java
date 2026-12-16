package vn.datvexe.trip.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/** Mo hinh xe ghep: khong co nha xe, moi tai xe tu quan ly xe, tuyen, ke hoach va chuyen cua minh. */
public final class Model {
    private Model() {}

    /** Khu vuc don / tra (quan tri vien quan ly). */
    @Entity(name = "Area") @Table(name = "areas") @Getter @Setter
    public static class Area {
        @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
        private String province;
        private String name;
        private String description;
        private double lat;
        private double lng;
        private boolean active = true;
    }

    @Entity(name = "Driver") @Table(name = "drivers") @Getter @Setter
    public static class Driver {
        public static final String PENDING = "PENDING", ACTIVE = "ACTIVE", LOCKED = "LOCKED";
        @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
        private Long userId;
        private String fullName;
        private String phone;
        private String licenseClass;
        private String licenseNumber;
        private LocalDate licenseExpiry;
        private String status = PENDING;
        private BigDecimal commissionRate = new BigDecimal("0.02"); // phi san 2% moi chuyen, chi tai xe chiu
        private Instant createdAt = Instant.now();
    }

    /** Anh giay to tai xe (2 mat GPLX). Luu trong DB (anh da nen ~200KB) de moi instance trip-service deu doc duoc. */
    @Entity(name = "DriverDocument") @Table(name = "driver_documents") @Getter @Setter
    public static class DriverDocument {
        @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
        private Long driverId;
        private String docType;
        private String contentType;
        private int sizeBytes;
        @Lob @Basic(fetch = FetchType.LAZY) @Column(columnDefinition = "MEDIUMBLOB") private byte[] data;
        private Instant uploadedAt;
    }

    @Entity(name = "Vehicle") @Table(name = "vehicles") @Getter @Setter
    public static class Vehicle {
        @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
        private Long driverId;
        private String plate;
        private String type;
        private int seatCount;
        private String brandModel;
        private String color;
        private Integer manufactureYear;
        private String status = "ACTIVE";
        private LocalDate registrationExpiry;
        private LocalDate insuranceExpiry;
        private String amenities;
    }

    @Entity(name = "Route") @Table(name = "routes") @Getter @Setter
    public static class Route {
        @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
        private Long driverId;
        private String originProvince;
        private String destinationProvince;
        private double distanceKm;
        private int durationMinutes;
        private BigDecimal seatPrice;
        private BigDecimal wholeCarPrice;
        private boolean active = true;

        @OneToMany(mappedBy = "route", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
        private List<RouteArea> areas = new ArrayList<>();

        public String name() { return originProvince + " → " + destinationProvince; }

        public List<RouteArea> side(String side) { return areas.stream().filter(a -> a.getSide().equals(side)).toList(); }
    }

    @Entity(name = "RouteArea") @Table(name = "route_areas") @IdClass(RouteArea.Key.class) @Getter @Setter
    public static class RouteArea {
        public static final String PICKUP = "PICKUP", DROPOFF = "DROPOFF";
        public record Key(Long route, Long area, String side) implements Serializable {
            public Key() { this(null, null, null); }
        }
        @Id @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "route_id") private Route route;
        @Id @ManyToOne(fetch = FetchType.EAGER) @JoinColumn(name = "area_id") private Area area;
        @Id private String side;
        private BigDecimal surcharge = BigDecimal.ZERO;
    }

    /** Ke hoach chay lap lai theo thu trong tuan. */
    @Entity(name = "Schedule") @Table(name = "schedules") @Getter @Setter
    public static class Schedule {
        @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
        private Long driverId;
        @ManyToOne(fetch = FetchType.EAGER) @JoinColumn(name = "route_id") private Route route;
        @ManyToOne(fetch = FetchType.EAGER) @JoinColumn(name = "vehicle_id") private Vehicle vehicle;
        @Convert(converter = LocalTimeConverter.class) @Column(columnDefinition = "TIME")
        private LocalTime departureTime;
        /** bit0 = Thu 2 ... bit6 = Chu nhat. */
        private int daysOfWeek = 127;
        private boolean active = true;

        public boolean runsOn(LocalDate d) { return (daysOfWeek & (1 << (d.getDayOfWeek().getValue() - 1))) != 0; }
    }

    /** vehicleId null = tai xe nghi ca ngay; co gia tri = chi xe do nghi (bao duong, dang kiem). */
    @Entity(name = "OffDay") @Table(name = "off_days") @Getter @Setter
    public static class OffDay {
        @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
        private Long driverId;
        private Long vehicleId;
        private LocalDate fromDate;
        private LocalDate toDate;
        private String reason;
        private Instant createdAt = Instant.now();

        public boolean covers(LocalDate d) { return !d.isBefore(fromDate) && !d.isAfter(toDate); }
    }

    @Entity(name = "Trip") @Table(name = "trips") @Getter @Setter
    public static class Trip {
        public static final String PLANNED = "PLANNED", OPEN = "OPEN", PICKING_UP = "PICKING_UP", RUNNING = "RUNNING",
                COMPLETED = "COMPLETED", CANCELLED = "CANCELLED";
        @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
        @ManyToOne(fetch = FetchType.EAGER) @JoinColumn(name = "driver_id") private Driver driver;
        @ManyToOne(fetch = FetchType.EAGER) @JoinColumn(name = "route_id") private Route route;
        @ManyToOne(fetch = FetchType.EAGER) @JoinColumn(name = "vehicle_id") private Vehicle vehicle;
        private Long scheduleId;
        /** Gio bat dau di don khach (UTC). */
        private Instant departureTime;
        private int seatCount;
        private BigDecimal seatPrice;
        private BigDecimal wholeCarPrice;
        private String status = PLANNED;
        private Instant confirmedAt;
        private String note;

        public Instant arriveAt() {
            return departureTime.plusSeconds(60L * (PICKUP_WINDOW_MIN + route.getDurationMinutes()));
        }
    }

    /** Chuyen THEO YEU CAU: khach dang, tai xe tu chon nhan. */
    @Entity(name = "RideRequest") @Table(name = "ride_requests") @Getter @Setter
    public static class RideRequest {
        public static final String OPEN = "OPEN", ACCEPTED = "ACCEPTED", PICKED_UP = "PICKED_UP", COMPLETED = "COMPLETED",
                CANCELLED = "CANCELLED", EXPIRED = "EXPIRED";
        @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
        private Long userId;
        private String contactName;
        private String contactPhone;
        @ManyToOne(fetch = FetchType.EAGER) @JoinColumn(name = "pickup_area_id") private Area pickupArea;
        private String pickupAddress;
        @ManyToOne(fetch = FetchType.EAGER) @JoinColumn(name = "dropoff_area_id") private Area dropoffArea;
        private String dropoffAddress;
        private Instant departureTime;
        private int passengers;
        private boolean privateCar;
        private double distanceKm;
        private BigDecimal price;
        private String note;
        private String status = OPEN;
        @ManyToOne(fetch = FetchType.EAGER) @JoinColumn(name = "driver_id") private Driver driver;
        @ManyToOne(fetch = FetchType.EAGER) @JoinColumn(name = "vehicle_id") private Vehicle vehicle;
        private Instant acceptedAt;
        private String cancelReason;
        private String createdIp;
        private Instant createdAt = Instant.now();
        @Version private long version;
    }

    /** Xe ghep di don lan luot: khach duoc don trong khoang 45 phut ke tu gio xuat phat. */
    public static final int PICKUP_WINDOW_MIN = 45;
}
