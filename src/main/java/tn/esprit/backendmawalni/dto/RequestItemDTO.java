package tn.esprit.backendmawalni.dto;

import lombok.*;
import java.math.BigDecimal;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class RequestItemDTO {
    private Long       itemId;
    private Long       serviceId;
    private String     serviceName;
    private String     companyName;
    private Integer    quantity;
    private BigDecimal unitPrice;
}
