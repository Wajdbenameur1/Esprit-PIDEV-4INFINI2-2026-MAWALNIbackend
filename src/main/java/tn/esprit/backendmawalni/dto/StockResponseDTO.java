package tn.esprit.backendmawalni.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class StockResponseDTO {
    private Long    serviceId;
    private String  serviceName;
    private Integer stockInitial;
    private Integer stockConsomme;
    private Integer stockRestant;
    private boolean lowStock; // true si stockRestant <= 5
}
