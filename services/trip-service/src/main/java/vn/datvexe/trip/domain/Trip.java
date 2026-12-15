package vn.datvexe.trip.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Entity @Table(name = "trips") @Getter @Setter
public class Trip {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.EAGER) @JoinColumn(name = "route_id") private Route route;
    @ManyToOne(fetch = FetchType.EAGER) @JoinColumn(name = "bus_id") private Bus bus;
    private Long operatorId;
    private Long scheduleId;
    private Instant departureTime;
    private int seatCount;
    private int stopCount;
    private String status = "SCHEDULED";

    /** Gio xe toi diem dung thu `order`. */
    public Instant timeAt(int order) {
        return departureTime.plusSeconds(60L * route.stopAt(order).getMinutesFromStart());
    }
}
