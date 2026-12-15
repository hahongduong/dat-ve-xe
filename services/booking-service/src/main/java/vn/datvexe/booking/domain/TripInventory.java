package vn.datvexe.booking.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Entity @Table(name = "trip_inventory") @Getter @Setter
public class TripInventory {
    @Id private Long tripId;
    private Long operatorId;
    private int seatCount;
    private int stopCount;
    private Instant departureTime;
    /** Nha xe da huy chuyen (trip.cancelled). */
    private boolean cancelled;
}
