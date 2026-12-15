package vn.datvexe.ridepool.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

public final class Entities {
    private Entities() {}

    @Entity(name = "PoolVehicle") @Table(name = "pool_vehicles") @Getter @Setter
    public static class PoolVehicle {
        @Id private String id;
        private int capacity;
        private double lat;
        private double lng;
        private boolean active;
    }

    @Entity(name = "PoolTrip") @Table(name = "pool_trips") @Getter @Setter
    public static class PoolTrip {
        @Id private Long id; // lay tu sequence truoc (thuat toan can id khi tao lo trinh)
        private String vehicleId;
        private int capacity;
        private double originLat;
        private double originLng;
        private Instant departAt;
        private String status;
        private String stopsJson;
        private double totalKm;
        private double totalMinutes;
        @Version private long version;
        private Instant createdAt = Instant.now();
        private Instant updatedAt = Instant.now();

        @PreUpdate void touch() { updatedAt = Instant.now(); }
    }

    @Entity(name = "RideRequestEntity") @Table(name = "ride_requests") @Getter @Setter
    public static class RideRequestEntity {
        @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
        private Long userId;
        private double pickupLat;
        private double pickupLng;
        private double dropoffLat;
        private double dropoffLng;
        private Instant earliestPickup;
        private Instant latestPickup;
        private int passengers;
        private String status;
        private Long poolTripId;
        private Instant pickupEta;
        private double distanceKm;
        private BigDecimal fare;
        private BigDecimal platformFee;
        private Instant createdAt = Instant.now();
        @Version private long version;
    }
}
