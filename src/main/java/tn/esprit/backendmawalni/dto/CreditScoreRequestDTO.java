package tn.esprit.backendmawalni.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreditScoreRequestDTO {

    // The credit score value to save/update
    private double scoreValue;

    // We link CreditScore to User using userId (avoids returning the full User object)
    private Long userId;
}
