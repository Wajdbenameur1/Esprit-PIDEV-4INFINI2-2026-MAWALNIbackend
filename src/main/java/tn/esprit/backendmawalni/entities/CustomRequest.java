package tn.esprit.backendmawalni.entities;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.*;
import tn.esprit.backendmawalni.entities.enums.CustomRequestStatus;
import tn.esprit.backendmawalni.entities.enums.DeliveryStatus;
import tn.esprit.backendmawalni.entities.enums.DeliveryType;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class CustomRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long requestId;

    private String title;
    private String description;

    @Enumerated(EnumType.STRING)
    private CustomRequestStatus status;

    @Enumerated(EnumType.STRING)
    private DeliveryType deliveryType;

    @Enumerated(EnumType.STRING)
    private DeliveryStatus deliveryStatus;

    private LocalDate estimatedDeliveryDate;
    private String    deliveryNotes;
    private String    relayPointName;
    private String    relayPointAddress;

    private LocalDateTime createdAt;
    private LocalDateTime deliveryStartedAt;

    // Offre acceptée
    private Long acceptedOfferId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "client_user_id", nullable = false)
    @JsonIgnoreProperties({"password", "loans", "complaints", "blogs", "creditScore",
            "partnerEntreprises", "hibernateLazyInitializer", "handler"})
    private User client;

    @OneToMany(mappedBy = "customRequest", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @JsonIgnoreProperties({"customRequest"})
    private List<RequestItem> items;

    @OneToMany(mappedBy = "customRequest", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @JsonIgnoreProperties({"customRequest"})
    private List<PartnerOffer> offers;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
        if (status == null)    status    = CustomRequestStatus.IN_PROGRESS;
    }
}
