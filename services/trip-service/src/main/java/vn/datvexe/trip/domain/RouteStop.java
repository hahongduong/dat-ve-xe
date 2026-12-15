package vn.datvexe.trip.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

@Entity @Table(name = "route_stops") @IdClass(RouteStop.Key.class) @Getter @Setter
public class RouteStop {
    public record Key(Long route, Integer stopOrder) implements Serializable {
        public Key() { this(null, null); }
    }

    @Id @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "route_id") private Route route;
    @Id private Integer stopOrder;
    @ManyToOne(fetch = FetchType.EAGER) @JoinColumn(name = "stop_id") private Stop stop;
    private int minutesFromStart;
    private double kmFromStart;
}
