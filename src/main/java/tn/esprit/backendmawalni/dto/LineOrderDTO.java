package tn.esprit.backendmawalni.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LineOrderDTO {

    private Long lineOrderId;
    private Integer quantity;
    private BigDecimal unitPrice;
    private BigDecimal totalPrice;

    // IDs pour les relations
    private Long commandId;
    private Long serviceId;

    // Informations supplémentaires (optionnel)
    private String serviceName;
}