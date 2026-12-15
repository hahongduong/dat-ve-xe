package vn.datvexe.trip.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity @Table(name = "operators") @Getter @Setter
public class Operator {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    private String name;
    private String hotline;
    /** Ty le hoa hong nen tang thu tren gia ve (0.08 = 8%). */
    private java.math.BigDecimal commissionRate;
}
