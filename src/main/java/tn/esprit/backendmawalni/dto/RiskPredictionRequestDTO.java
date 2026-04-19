package tn.esprit.backendmawalni.dto;

// ====================================================================
//  LOCALISATION :
//  src/main/java/tn/esprit/backendmawalni/dto/RiskPredictionRequestDTO.java
//
//  Ce DTO est envoyé à la FastAPI DSO1 :
//  POST http://localhost:8000/api/dso1/predict
//
//  Les noms JSON (snake_case) doivent correspondre exactement
//  aux champs du modèle Pydantic dans main.py
// ====================================================================

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class RiskPredictionRequestDTO {

    // ── Features brutes (ordre identique au notebook RAW_FEATURES) ──

    @JsonProperty("credit_score")
    private double creditScore;

    @JsonProperty("debt_ratio")
    private double debtRatio;

    @JsonProperty("cash_flow")
    private double cashFlow;

    @JsonProperty("salary")
    private double salary;

    @JsonProperty("location_risk")
    private double locationRisk;

    @JsonProperty("sector_risk")
    private double sectorRisk;

    @JsonProperty("guarantor_amount")
    private double guarantorAmount;

    @JsonProperty("max_amount")
    private double maxAmount;

    // ── Agrégations financial_snapshot ─────────────────────────────

    @JsonProperty("avg_cash_flow")
    private double avgCashFlow;

    @JsonProperty("min_cash_flow")
    private double minCashFlow;

    @JsonProperty("max_cash_flow")
    private double maxCashFlow;

    @JsonProperty("avg_debt_ratio")
    private double avgDebtRatio;

    @JsonProperty("cash_flow_stability")
    private double cashFlowStability;

    // ── Agrégations revenue / expenses ─────────────────────────────

    @JsonProperty("total_rev")
    private double totalRev;

    @JsonProperty("total_exp")
    private double totalExp;

    // ── Features engineered (notebook Feature Engineering) ─────────

    @JsonProperty("family_burden")
    private double familyBurden;

    @JsonProperty("guarantor_ratio")
    private double guarantorRatio;

    @JsonProperty("expense_revenue_ratio")
    private double expenseRevenueRatio;

    @JsonProperty("net_repayment_capacity")
    private double netRepaymentCapacity;

    @JsonProperty("is_owner")
    private double isOwner;

    @JsonProperty("marital_enc")
    private double maritalEnc;

    @JsonProperty("number_of_children")
    private double numberOfChildren;
}