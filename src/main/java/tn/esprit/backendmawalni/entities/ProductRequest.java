package tn.esprit.backendmawalni.entities;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.*;
import tn.esprit.backendmawalni.entities.enums.DeliveryType;
import tn.esprit.backendmawalni.entities.enums.RequestStatus;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class ProductRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long requestId;

    private String productName;
    private String description;
    private Integer quantity;
    private String sector;          // secteur ciblé pour notifier les partenaires

    @Enumerated(EnumType.STRING)
    private RequestStatus status;

    @Enumerated(EnumType.STRING)
    private DeliveryType deliveryType;  // AUTO : qty>10 → HOME_DELIVERY, sinon RELAY_POINT

    private String relayPointName;
    private String relayPointAddress;

    private LocalDateTime createdAt;

    // Offre sélectionnée par le client
    private Long selectedOfferId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "client_user_id", nullable = false)
    @JsonIgnoreProperties({"password", "loans", "complaints", "blogs", "creditScore",
            "partnerEntreprises", "hibernateLazyInitializer", "handler"})
    private User client;

    @OneToMany(mappedBy = "productRequest", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @JsonIgnoreProperties({"productRequest"})
    private List<OfferResponse> offers;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
        if (status == null)    status    = RequestStatus.PENDING;
        if (quantity != null)  deliveryType = quantity > 10 ? DeliveryType.HOME_DELIVERY : DeliveryType.RELAY_POINT;
    }
}
