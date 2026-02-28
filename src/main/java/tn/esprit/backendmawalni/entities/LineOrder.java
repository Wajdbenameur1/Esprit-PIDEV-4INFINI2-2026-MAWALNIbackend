package tn.esprit.backendmawalni.entities;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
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

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "command_id", nullable = false)
    @JsonIgnoreProperties({"user", "service", "hibernateLazyInitializer", "handler"})
    private Command command;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "service_id", nullable = false)
    @JsonIgnoreProperties({"partnerEntreprise", "hibernateLazyInitializer", "handler"})
    private Service service;
}