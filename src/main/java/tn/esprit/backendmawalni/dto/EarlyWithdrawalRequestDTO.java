package tn.esprit.backendmawalni.dto;

import jakarta.validation.constraints.*;
import lombok.*;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EarlyWithdrawalRequestDTO {

    @NotNull(message = "Refunded amount is required")
    @Positive(message = "Refunded amount must be greater than 0")
    private Double refundedAmount;

    @NotNull(message = "Applied interest rate is required")
    @DecimalMin(value = "0.0", inclusive = true, message = "Applied interest rate must be greater than or equal to 0")
    @DecimalMax(value = "100.0", inclusive = true, message = "Applied interest rate must be less than or equal to 100")
    private Double appliedInterestRate;

    // Optional: if null, service will default to now()
    private LocalDateTime withdrawalDate;
}