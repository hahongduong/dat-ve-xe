package vn.datvexe.trip.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity @Table(name = "routes") @Getter @Setter
public class Route {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    private Long operatorId;
    private String code;
    private String name;
    private BigDecimal pricePerKm;

    @OneToMany(mappedBy = "route", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("stopOrder ASC")
    private List<RouteStop> stops = new ArrayList<>();

    public RouteStop stopAt(int order) {
        if (order < 0 || order >= stops.size()) throw new IllegalArgumentException("stop_order ngoai pham vi");
        return stops.get(order);
    }
}
