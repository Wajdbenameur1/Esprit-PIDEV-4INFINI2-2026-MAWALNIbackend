package tn.esprit.backendmawalni.entities;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class OfferResponse {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long offerId;

    private BigDecimal proposedPrice;
    private LocalDate  estimatedDeliveryDate;
    private String     notes;
    private boolean    selected = false;

    private LocalDateTime createdAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "request_id", nullable = false)
    @JsonIgnoreProperties({"offers", "client", "hibernateLazyInitializer", "handler"})
    private ProductRequest productRequest;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "partner_entreprise_id", nullable = false)
    @JsonIgnoreProperties({"services", "user", "hibernateLazyInitializer", "handler"})
    private PartnerEntreprise partnerEntreprise;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
    }
}
