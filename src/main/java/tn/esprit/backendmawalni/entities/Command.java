package tn.esprit.backendmawalni.entities;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tn.esprit.backendmawalni.entities.enums.CommandStatus;
import tn.esprit.backendmawalni.entities.enums.DeliveryStatus;
import tn.esprit.backendmawalni.entities.enums.DeliveryType;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Command {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long commandId;

    @NotBlank(message = "Le montant est obligatoire")
    @Pattern(
            regexp = "^\\d+(\\.\\d{1,2})?$",
            message = "Le montant doit être un nombre valide (ex: 1500.00)"
    )
    private String amount;

    @Enumerated(EnumType.STRING)
    private CommandStatus status;

    private LocalDateTime createdAt;

    private boolean discountApplied = false;
    private String  discountOption;
    private Double  originalTotal;

    @Enumerated(EnumType.STRING)
    private DeliveryStatus deliveryStatus;

    @Enumerated(EnumType.STRING)
    private DeliveryType deliveryType;

    private LocalDate estimatedDeliveryDate;
    private String    deliveryNotes;
    private String    relayPointName;
    private String    relayPointAddress;

    @NotNull(message = "L'utilisateur est obligatoire")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    @JsonIgnoreProperties({"partnerEntreprises", "password", "salary",
            "cardAccounts", "loans", "complaints", "blogs", "creditScore",
            "hibernateLazyInitializer", "handler"})
    private User user;

    @NotNull(message = "Le service est obligatoire")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "service_id", nullable = false)
    @JsonIgnoreProperties({"partnerEntreprise", "hibernateLazyInitializer", "handler"})
    private Service service;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (status == null) {
            status = CommandStatus.PENDING;
        }
    }
}