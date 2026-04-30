package tn.esprit.backendmawalni.dto;

import lombok.Data;

@Data
public class CreditScoringRequestDTO {
    private Double salary;

    private Integer email_verified;
    private Integer bank_verified;
    private Integer id_verified;
    private Integer payslip_verified;

    private Integer is_owner;
    private Integer is_married;
    private Integer number_of_children;
    private Integer is_active;

    private Double total_loans;
    private Double loan_approval_rate;
    private Double loan_rejection_rate;
    private Double avg_loan_amount;
    private Double avg_interest_rate;
    private Double avg_duration;
    private Integer has_insurance;

    private Double total_repayments;
    private Double late_payment_rate;
    private Double payment_reliability;
    private Double total_paid_amount;
    private Double avg_payment_amount;

    private Double total_penalties;
    private Double months_with_penalty;

    private Double avg_risk_score;
    private Double avg_debt_ratio;
    private Double avg_cash_flow;
    private Double avg_location_risk;
    private Double avg_sector_risk;
    private Double high_risk_count;
    private Double low_risk_count;
    private Integer approved_reco;
    private Double nb_assessments;

    private Double avg_revenue;
    private Double avg_cash_flow_fin;
    private Double avg_debt_ratio_fin;
    private Double pct_positive_cf;
}