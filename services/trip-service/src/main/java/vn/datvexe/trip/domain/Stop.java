package vn.datvexe.trip.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity @Table(name = "stops") @Getter @Setter
public class Stop {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    private String name;
    private String province;
    private String address;
    private double lat;
    private double lng;
}
