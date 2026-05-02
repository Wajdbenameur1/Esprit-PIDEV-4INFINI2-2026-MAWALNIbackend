package tn.esprit.backendmawalni.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommissionReportDTO {

    private Long partnerEntrepriseId;
    private String partnerName;
    private String companyName;
    private String period;          // e.g. "S1 2026"
    private double totalSales;
    private double commissionRate;  // 0.02
    private double commissionAmount;
    private double netAmount;       // totalSales - commissionAmount
    private List<PaymentDetailDTO> payments;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PaymentDetailDTO {
        private Long paymentId;
        private String transactionId;
        private String amount;
        private String currency;
        private String status;
        private String createdAt;
        private String serviceName;
        private String clientName;
    }
}
