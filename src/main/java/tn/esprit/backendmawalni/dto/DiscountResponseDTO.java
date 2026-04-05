package tn.esprit.backendmawalni.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DiscountResponseDTO {
    private String option;          // "A" ou "B"
    private double originalTotal;
    private double discountedTotal;
    private double savedAmount;
    private String description;
}
