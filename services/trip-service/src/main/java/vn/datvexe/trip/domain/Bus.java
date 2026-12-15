package vn.datvexe.trip.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity @Table(name = "buses") @Getter @Setter
public class Bus {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    private Long operatorId;
    private String plate;
    private String type;
    private int seatCount;
}
