package tn.esprit.backendmawalni.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommandDTO {

    private Long          commandId;
    private String        amount;
    private String        status;
    private LocalDateTime createdAt;

    // Relations
    private Long          userId;
    private Long          serviceId;
    private String        userName;
    private String        serviceName;

    // Remise
    private boolean       discountApplied;
    private String        discountOption;
    private Double        originalTotal;
    private String        originalAmount;
    private Integer       discountPercentage;
}
