package tn.esprit.backendmawalni.dto;

import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreditScoreResponseDTO {

    private Long creditScoreId;

    private double scoreValue;

    private LocalDateTime lastUpdated;

    // The linked user id (OneToOne)
    private Long userId;
}
