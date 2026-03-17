package tn.esprit.backendmawalni.entities;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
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

    @NotNull(message = "La quantité est obligatoire")
    @Min(value = 1, message = "La quantité doit être au minimum 1")
    @Max(value = 300, message = "La quantité ne peut pas dépasser 300")
    private Integer quantity;

    @NotNull(message = "Le prix unitaire est obligatoire")
    @DecimalMin(value = "0.01", message = "Le prix unitaire doit être supérieur à 0")
    @Digits(integer = 10, fraction = 2, message = "Le prix unitaire doit avoir au maximum 2 décimales")
    private BigDecimal unitPrice;

    // Calculé automatiquement : quantity × unitPrice
    private BigDecimal totalPrice;

    @NotNull(message = "La commande est obligatoire")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "command_id", nullable = false)
    @JsonIgnoreProperties({"user", "service", "hibernateLazyInitializer", "handler"})
    private Command command;

    @NotNull(message = "Le service est obligatoire")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "service_id", nullable = false)
    @JsonIgnoreProperties({"partnerEntreprise", "hibernateLazyInitializer", "handler"})
    private Service service;
}