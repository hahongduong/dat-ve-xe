package vn.datvexe.trip.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalTime;

@Entity @Table(name = "schedules") @Getter @Setter
public class Schedule {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.EAGER) @JoinColumn(name = "route_id") private Route route;
    @ManyToOne(fetch = FetchType.EAGER) @JoinColumn(name = "bus_id") private Bus bus;
    private LocalTime departureTime;
    private boolean active = true;
}
