package tn.esprit.backendmawalni.entities;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.*;
import tn.esprit.backendmawalni.entities.enums.OfferStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class PartnerOffer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long offerId;

    private BigDecimal totalPrice;
    private Integer    deliveryDays;
    private String     notes;

    @Enumerated(EnumType.STRING)
    private OfferStatus status;

    private LocalDateTime createdAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "request_id", nullable = false)
    @JsonIgnoreProperties({"items", "offers", "client", "hibernateLazyInitializer", "handler"})
    private CustomRequest customRequest;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "partner_entreprise_id", nullable = false)
    @JsonIgnoreProperties({"services", "user", "hibernateLazyInitializer", "handler"})
    private PartnerEntreprise partnerEntreprise;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
        if (status == null)    status    = OfferStatus.PENDING;
    }
}
