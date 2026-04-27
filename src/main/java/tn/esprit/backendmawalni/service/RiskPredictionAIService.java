package tn.esprit.backendmawalni.service;

// ====================================================================
//  LOCALISATION :
//  src/main/java/tn/esprit/backendmawalni/service/RiskPredictionAIService.java
//
//  Ce service :
//  1. Lit les données depuis la base (risk_assessment, financial_snapshot,
//     expenses, revenue, user)
//  2. Reproduit le Feature Engineering du notebook DSO1
//  3. Appelle POST http://localhost:8000/api/dso1/predict (FastAPI)
//  4. Retourne le RiskPredictionDTO à Angular
//
//  Compatible avec :
//  - Project.java      : guarantorAmount, maxAmount, user
//  - RiskAssessment.java: creditScore (Integer), debtRatio, cashFlow,
//                         salary, locationRisk, sectorRisk
//  - User.java         : salary, maritalStatus, housingStatus, numberOfChildren
// ====================================================================

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import tn.esprit.backendmawalni.dto.RiskPredictionDTO;
import tn.esprit.backendmawalni.dto.RiskPredictionRequestDTO;
import tn.esprit.backendmawalni.entities.Expenses;
import tn.esprit.backendmawalni.entities.Project;
import tn.esprit.backendmawalni.entities.RiskAssessment;
import tn.esprit.backendmawalni.entities.Revenue;
import tn.esprit.backendmawalni.entities.User;
import tn.esprit.backendmawalni.repository.ExpensesRepository;
import tn.esprit.backendmawalni.repository.FinancialSnapshotRepository;
import tn.esprit.backendmawalni.repository.RiskAssessmentRepository;
import tn.esprit.backendmawalni.repository.RevenueRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class RiskPredictionAIService {

    // ── URL FastAPI  (définie dans application.properties) ────────────
    @Value("${dso1.api.url:http://localhost:8001}")
    private String dso1ApiUrl;

    private final WebClient.Builder           webClientBuilder;
    private final FinancialSnapshotRepository snapshotRepo;
    private final RevenueRepository           revenueRepo;
    private final ExpensesRepository          expensesRepo;
    private final RiskAssessmentRepository    riskAssessmentRepo;

    // ────────────────────────────────────────────────────────────────────
    //  Méthode principale
    // ────────────────────────────────────────────────────────────────────
    public RiskPredictionDTO predictRisk(Project project) {

        // 1. Construire le vecteur de features
        RiskPredictionRequestDTO req = buildFeatures(project);

        // 2. Appeler la FastAPI
        try {
            WebClient client = webClientBuilder
                    .baseUrl(dso1ApiUrl)
                    .build();

            RiskPredictionDTO result = client.post()
                    .uri("http://localhost:8001/api/dso1/predict")
                    .bodyValue(req)
                    .retrieve()
                    .bodyToMono(RiskPredictionDTO.class)
                    .block();

            log.info("[DSO1] projectId={} → level={}, score={:.2f}, p_high={:.4f}",
                    project.getProjectId(),
                    result != null ? result.getRiskLevel()         : "null",
                    result != null ? result.getComputedRiskScore() : 0.0,
                    result != null ? result.getProbabilityHigh()   : 0.0);

            return result;

        } catch (Exception e) {
            // FastAPI down ou timeout → fallback MEDIUM pour ne pas bloquer l'UI
            log.error("[DSO1] FastAPI indisponible (projectId={}) : {}",
                    project.getProjectId(), e.getMessage());

            RiskPredictionDTO fallback = new RiskPredictionDTO();
            fallback.setRiskLevel("MEDIUM");
            fallback.setComputedRiskScore(50.0);
            fallback.setProbabilityHigh(0.5);
            fallback.setProbabilityLowMed(0.5);
            fallback.setHighRisk(false);
            return fallback;
        }
    }

    // ────────────────────────────────────────────────────────────────────
    //  Feature Engineering — reproduit EXACTEMENT le notebook DSO1
    // ────────────────────────────────────────────────────────────────────
    private RiskPredictionRequestDTO buildFeatures(Project project) {

        Long projectId = project.getProjectId();
        User user      = project.getUser();

        // ── A. Profil utilisateur (depuis User.java) ─────────────────
        //    User.salary          → Double
        //    User.maritalStatus   → enum MaritalStatus (MARRIED/SINGLE/DIVORCED)
        //    User.housingStatus   → enum HousingStatus (OWNER/TENANT/OTHER)
        //    User.numberOfChildren → Integer

        double salary   = (user != null && user.getSalary()           != null)
                ? user.getSalary() : 0.0;
        int    children = (user != null && user.getNumberOfChildren() != null)
                ? user.getNumberOfChildren() : 0;

        String maritalStr = (user != null && user.getMaritalStatus() != null)
                ? user.getMaritalStatus().name() : "SINGLE";
        String housingStr = (user != null && user.getHousingStatus() != null)
                ? user.getHousingStatus().name() : "TENANT";

        // Encodage identique au notebook
        double maritalEnc   = "MARRIED".equals(maritalStr) ? 1.0 : 0.0;
        double isOwner      = "OWNER".equals(housingStr)   ? 1.0 : 0.0;
        double familyBurden = children + maritalEnc;

        // ── B. Agrégations financial_snapshot ────────────────────────
        //    FinancialSnapshot contient : cashFlow, debtRatio
        //    Agrégation : AVG, MIN, MAX, STDDEV de cashFlow ; AVG de debtRatio

        List<Object[]> snapAgg = snapshotRepo.aggregateByProject(projectId);
        double avgCashFlow = 0.0, minCashFlow = 0.0, maxCashFlow = 0.0,
                stdCashFlow = 0.0, avgDebtRatio = 0.0;

        if (!snapAgg.isEmpty() && snapAgg.get(0) != null) {
            Object[] row = snapAgg.get(0);
            avgCashFlow  = toDouble(row[0]);
            minCashFlow  = toDouble(row[1]);
            maxCashFlow  = toDouble(row[2]);
            stdCashFlow  = toDouble(row[3]);   // peut être null si 1 snapshot
            avgDebtRatio = toDouble(row[4]);
        }

        // cash_flow_stability = avg_cf / (std_cf + 1)  si avg_cf != 0
        double cashFlowStability = (avgCashFlow != 0.0)
                ? avgCashFlow / (stdCashFlow + 1.0) : 0.0;

        // ── C. Totaux revenue / expenses ──────────────────────────────
        List<Revenue>  revenues = revenueRepo.findByProject(project);
        List<Expenses> expenses = expensesRepo.findByProject_ProjectId(projectId);

        double totalRev = revenues.stream().mapToDouble(Revenue::getAmount).sum();
        double totalExp = expenses.stream().mapToDouble(Expenses::getAmount).sum();

        // ── D. Risk Assessment (depuis RiskAssessment.java) ───────────
        //    creditScore  → Integer (attention au cast)
        //    debtRatio    → Double
        //    cashFlow     → Double
        //    salary       → Double (on préfère celle de User si disponible)
        //    locationRisk → Double
        //    sectorRisk   → Double

        double creditScore  = 500.0;   // médiane du dataset comme fallback
        double debtRatio    = avgDebtRatio > 0.0 ? avgDebtRatio : 0.3;
        double cashFlow     = avgCashFlow;
        double locationRisk = 0.5;
        double sectorRisk   = 0.5;

        // Lecture depuis la table risk_assessment
        // RiskAssessment.project est un @ManyToOne → on cherche par project_id
        java.util.Optional<RiskAssessment> optRA =
                riskAssessmentRepo.findByProject_ProjectId(projectId);

        if (optRA.isPresent()) {
            RiskAssessment ra = optRA.get();

            // creditScore est Integer dans ton entité → cast vers double
            if (ra.getCreditScore()  != null) creditScore  = ra.getCreditScore().doubleValue();
            if (ra.getDebtRatio()    != null) debtRatio    = ra.getDebtRatio();
            if (ra.getCashFlow()     != null) cashFlow     = ra.getCashFlow();
            if (ra.getLocationRisk() != null) locationRisk = ra.getLocationRisk();
            if (ra.getSectorRisk()   != null) sectorRisk   = ra.getSectorRisk();
            // salary dans RiskAssessment aussi disponible (mais on préfère User.salary)
            if (salary == 0.0 && ra.getSalary() != null) salary = ra.getSalary();
        }

        // ── E. Features engineered ────────────────────────────────────
        //    Variables dérivées, identiques au notebook

        double guarantorAmount  = (project.getGuarantorAmount() != null)
                ? project.getGuarantorAmount() : 0.0;
        double maxAmount        = (project.getMaxAmount() != null && project.getMaxAmount() > 0)
                ? project.getMaxAmount() : 1.0;

        double guarantorRatio   = guarantorAmount / (maxAmount + 1.0);
        double expRevRatio      = totalExp        / (totalRev  + 1.0);
        double netRepayCapacity = salary          * (1.0 - debtRatio);

        // ── F. Assemblage du DTO ──────────────────────────────────────
        RiskPredictionRequestDTO req = new RiskPredictionRequestDTO();
        req.setCreditScore(creditScore);
        req.setDebtRatio(debtRatio);
        req.setCashFlow(cashFlow);
        req.setSalary(salary);
        req.setLocationRisk(locationRisk);
        req.setSectorRisk(sectorRisk);
        req.setGuarantorAmount(guarantorAmount);
        req.setMaxAmount(maxAmount);
        req.setAvgCashFlow(avgCashFlow);
        req.setMinCashFlow(minCashFlow);
        req.setMaxCashFlow(maxCashFlow);
        req.setAvgDebtRatio(avgDebtRatio);
        req.setCashFlowStability(cashFlowStability);
        req.setTotalRev(totalRev);
        req.setTotalExp(totalExp);
        req.setFamilyBurden(familyBurden);
        req.setGuarantorRatio(guarantorRatio);
        req.setExpenseRevenueRatio(expRevRatio);
        req.setNetRepaymentCapacity(netRepayCapacity);
        req.setIsOwner(isOwner);
        req.setMaritalEnc(maritalEnc);
        req.setNumberOfChildren((double) children);
        return req;
    }

    // ── Helper null-safe ─────────────────────────────────────────────
    private double toDouble(Object o) {
        if (o == null) return 0.0;
        try { return ((Number) o).doubleValue(); }
        catch (ClassCastException e) { return 0.0; }
    }
}