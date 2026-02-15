package tn.esprit.backendmawalni.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class LineOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long lineOrderId;

    private Integer quantity;

    private BigDecimal unitPrice;

    private BigDecimal totalPrice;


    // N -> 1 Command
    @ManyToOne
    @JoinColumn(name = "command_id", nullable = false)
    private Command command;

    // N -> 1 Service
    @ManyToOne
    @JoinColumn(name = "service_id", nullable = false)
    private Service service;

}
