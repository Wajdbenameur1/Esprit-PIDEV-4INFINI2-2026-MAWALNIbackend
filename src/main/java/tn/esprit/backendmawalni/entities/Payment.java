package tn.esprit.backendmawalni.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long paymentId;

    private String amount;

    private String currency = "TND";

    private String paymentMethod; // CARD, CASH, TRANSFER

    private String transactionId;

    private String feeProvider;

    private String tax;

    private String status = "PENDING"; // PENDING, SUCCESS, FAILED

    private LocalDateTime createdAt;

    @OneToOne
    @JoinColumn(name = "command_id", unique = true)
    private Command command;
}
