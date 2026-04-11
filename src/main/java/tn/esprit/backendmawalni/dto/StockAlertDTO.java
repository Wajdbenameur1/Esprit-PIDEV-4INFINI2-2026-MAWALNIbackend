package tn.esprit.backendmawalni.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class StockAlertDTO {
    private Long   serviceId;
    private String serviceName;
    private Integer stockRestant;
    private Long   partnerEntrepriseId;
    private String partnerName;
    private String message;
}
