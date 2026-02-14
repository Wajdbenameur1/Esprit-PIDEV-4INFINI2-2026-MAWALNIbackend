package tn.esprit.backendmawalni.services.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.backendmawalni.dto.TransactionRiskAssessmentDTO;
import tn.esprit.backendmawalni.entities.AccountTransaction;
import tn.esprit.backendmawalni.entities.TransactionRiskAssessment;
import tn.esprit.backendmawalni.entities.enums.RiskLevel;
import tn.esprit.backendmawalni.entities.enums.TransactionType;
import tn.esprit.backendmawalni.exceptions.ResourceNotFoundException;
import tn.esprit.backendmawalni.repositories.AccountTransactionRepository;
import tn.esprit.backendmawalni.repositories.TransactionRiskAssessmentRepository;
import tn.esprit.backendmawalni.services.ITransactionRiskAssessmentService;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class TransactionRiskAssessmentServiceImpl implements ITransactionRiskAssessmentService {

    private static final Logger log = LoggerFactory.getLogger(TransactionRiskAssessmentServiceImpl.class);

    private final TransactionRiskAssessmentRepository assessmentRepository;
    private final AccountTransactionRepository transactionRepository;

    private static final BigDecimal LOW_RISK_THRESHOLD = new BigDecimal("1000");
    private static final BigDecimal MEDIUM_RISK_THRESHOLD = new BigDecimal("5000");
    private static final BigDecimal HIGH_RISK_THRESHOLD = new BigDecimal("10000");

    @Autowired
    public TransactionRiskAssessmentServiceImpl(TransactionRiskAssessmentRepository assessmentRepository,
                                                AccountTransactionRepository transactionRepository) {
        this.assessmentRepository = assessmentRepository;
        this.transactionRepository = transactionRepository;
    }

    @Override
    public TransactionRiskAssessmentDTO createAssessment(TransactionRiskAssessmentDTO assessmentDTO) {
        log.info("Creating new risk assessment for transaction ID: {}", assessmentDTO.getTransactionId());

        TransactionRiskAssessment assessment = new TransactionRiskAssessment();
        assessment.setRiskLevel(assessmentDTO.getRiskLevel());
        assessment.setRiskScore(assessmentDTO.getRiskScore());
        assessment.setRiskFactors(assessmentDTO.getRiskFactors());
        assessment.setAssessmentDate(LocalDateTime.now());
        assessment.setIsFlagged(assessmentDTO.getIsFlagged() != null ? assessmentDTO.getIsFlagged() : false);
        assessment.setNotes(assessmentDTO.getNotes());

        if (assessmentDTO.getTransactionId() != null) {
            AccountTransaction transaction = transactionRepository.findById(assessmentDTO.getTransactionId())
                    .orElseThrow(() -> new ResourceNotFoundException("AccountTransaction", "transactionId", assessmentDTO.getTransactionId()));
            assessment.setTransaction(transaction);
        }

        TransactionRiskAssessment savedAssessment = assessmentRepository.save(assessment);
        log.info("Risk assessment created with ID: {}", savedAssessment.getRiskAssessmentId());

        return convertToDTO(savedAssessment);
    }

    @Override
    @Transactional(readOnly = true)
    public TransactionRiskAssessmentDTO getAssessmentById(Long id) {
        log.info("Fetching risk assessment with ID: {}", id);

        TransactionRiskAssessment assessment = assessmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("TransactionRiskAssessment", "riskAssessmentId", id));

        return convertToDTO(assessment);
    }

    @Override
    @Transactional(readOnly = true)
    public TransactionRiskAssessmentDTO getAssessmentByTransaction(Long transactionId) {
        log.info("Fetching risk assessment for transaction ID: {}", transactionId);

        TransactionRiskAssessment assessment = assessmentRepository.findByTransactionTransactionId(transactionId)
                .orElseThrow(() -> new ResourceNotFoundException("TransactionRiskAssessment", "transactionId", transactionId));

        return convertToDTO(assessment);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TransactionRiskAssessmentDTO> getAllAssessments() {
        log.info("Fetching all risk assessments");

        return assessmentRepository.findAll().stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    @Override
    public TransactionRiskAssessmentDTO updateAssessment(Long id, TransactionRiskAssessmentDTO assessmentDTO) {
        log.info("Updating risk assessment with ID: {}", id);

        TransactionRiskAssessment existingAssessment = assessmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("TransactionRiskAssessment", "riskAssessmentId", id));

        existingAssessment.setRiskLevel(assessmentDTO.getRiskLevel());
        existingAssessment.setRiskScore(assessmentDTO.getRiskScore());
        existingAssessment.setRiskFactors(assessmentDTO.getRiskFactors());
        existingAssessment.setIsFlagged(assessmentDTO.getIsFlagged());
        existingAssessment.setNotes(assessmentDTO.getNotes());

        TransactionRiskAssessment updatedAssessment = assessmentRepository.save(existingAssessment);
        log.info("Risk assessment updated successfully with ID: {}", id);

        return convertToDTO(updatedAssessment);
    }

    @Override
    public void deleteAssessment(Long id) {
        log.info("Deleting risk assessment with ID: {}", id);

        TransactionRiskAssessment assessment = assessmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("TransactionRiskAssessment", "riskAssessmentId", id));

        assessmentRepository.delete(assessment);
        log.info("Risk assessment deleted successfully with ID: {}", id);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TransactionRiskAssessmentDTO> getAssessmentsByRiskLevel(RiskLevel riskLevel) {
        log.info("Fetching assessments with risk level: {}", riskLevel);

        return assessmentRepository.findByRiskLevel(riskLevel).stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<TransactionRiskAssessmentDTO> getFlaggedAssessments() {
        log.info("Fetching flagged assessments");

        return assessmentRepository.findByIsFlaggedTrue().stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<TransactionRiskAssessmentDTO> getAssessmentsWithScoreGreaterThan(BigDecimal score) {
        log.info("Fetching assessments with score greater than: {}", score);

        return assessmentRepository.findByRiskScoreGreaterThan(score).stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public Long countAssessmentsByRiskLevel(RiskLevel riskLevel) {
        log.info("Counting assessments for risk level: {}", riskLevel);

        return assessmentRepository.countByRiskLevel(riskLevel);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TransactionRiskAssessmentDTO> getHighRiskFlaggedAssessments() {
        log.info("Fetching high risk flagged assessments");

        return assessmentRepository.findHighRiskFlaggedAssessments().stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    @Override
    public TransactionRiskAssessmentDTO assessTransaction(Long transactionId) {
        log.info("Auto-assessing transaction with ID: {}", transactionId);

        AccountTransaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new ResourceNotFoundException("AccountTransaction", "transactionId", transactionId));

        if (assessmentRepository.findByTransactionTransactionId(transactionId).isPresent()) {
            throw new IllegalStateException("Risk assessment already exists for this transaction");
        }

        TransactionRiskAssessment assessment = new TransactionRiskAssessment();
        assessment.setTransaction(transaction);
        assessment.setAssessmentDate(LocalDateTime.now());

        BigDecimal riskScore = calculateRiskScore(transaction);
        assessment.setRiskScore(riskScore);

        RiskLevel riskLevel = determineRiskLevel(riskScore);
        assessment.setRiskLevel(riskLevel);

        List<String> riskFactors = identifyRiskFactors(transaction);
        assessment.setRiskFactors(String.join(", ", riskFactors));

        assessment.setIsFlagged(riskLevel == RiskLevel.HIGH);

        if (assessment.getIsFlagged()) {
            assessment.setNotes("Transaction automatiquement signalée pour révision manuelle");
        }

        TransactionRiskAssessment savedAssessment = assessmentRepository.save(assessment);
        log.info("Auto-assessment completed. Risk level: {}, Score: {}", riskLevel, riskScore);

        return convertToDTO(savedAssessment);
    }

    private BigDecimal calculateRiskScore(AccountTransaction transaction) {
        BigDecimal score = BigDecimal.ZERO;

        // Score basé sur le montant
        BigDecimal amount = transaction.getAmount();
        if (amount.compareTo(HIGH_RISK_THRESHOLD) > 0) {
            score = score.add(new BigDecimal("40"));
        } else if (amount.compareTo(MEDIUM_RISK_THRESHOLD) > 0) {
            score = score.add(new BigDecimal("25"));
        } else if (amount.compareTo(LOW_RISK_THRESHOLD) > 0) {
            score = score.add(new BigDecimal("10"));
        }

        // Score basé sur le type de transaction
        if (transaction.getTransactionType() == TransactionType.MICROCREDIT) {
            score = score.add(new BigDecimal("20")); // Microcrédit = risque élevé
        } else if (transaction.getTransactionType() == TransactionType.PURCHASE) {
            score = score.add(new BigDecimal("10")); // Achat = risque moyen
        }
        // RECHARGE = risque faible, pas d'ajout au score

        // Score basé sur l'heure de la transaction
        LocalDateTime transactionDate = transaction.getTransactionDate();
        int hour = transactionDate.getHour();
        if (hour >= 0 && hour < 6) {
            score = score.add(new BigDecimal("20")); // Transaction nocturne
        }

        return score.min(new BigDecimal("100"));
    }

    private RiskLevel determineRiskLevel(BigDecimal score) {
        if (score.compareTo(new BigDecimal("50")) >= 0) {
            return RiskLevel.HIGH;
        } else if (score.compareTo(new BigDecimal("25")) >= 0) {
            return RiskLevel.MEDIUM;
        } else {
            return RiskLevel.LOW;
        }
    }

    private List<String> identifyRiskFactors(AccountTransaction transaction) {
        List<String> factors = new ArrayList<>();

        // Vérifier le montant
        if (transaction.getAmount().compareTo(HIGH_RISK_THRESHOLD) > 0) {
            factors.add("Montant élevé (>" + HIGH_RISK_THRESHOLD + ")");
        }

        // Vérifier le type de transaction
        if (transaction.getTransactionType() == TransactionType.MICROCREDIT) {
            factors.add("Type: Microcrédit");
        } else if (transaction.getTransactionType() == TransactionType.PURCHASE) {
            factors.add("Type: Achat");
        }

        // Vérifier l'heure
        int hour = transaction.getTransactionDate().getHour();
        if (hour >= 0 && hour < 6) {
            factors.add("Transaction nocturne (00h-06h)");
        }

        // Vérifier le jour de la semaine
        int dayOfWeek = transaction.getTransactionDate().getDayOfWeek().getValue();
        if (dayOfWeek == 6 || dayOfWeek == 7) {
            factors.add("Transaction le weekend");
        }

        if (factors.isEmpty()) {
            factors.add("Aucun facteur de risque majeur identifié");
        }

        return factors;
    }

    private TransactionRiskAssessmentDTO convertToDTO(TransactionRiskAssessment assessment) {
        TransactionRiskAssessmentDTO dto = new TransactionRiskAssessmentDTO();
        dto.setRiskAssessmentId(assessment.getRiskAssessmentId());
        dto.setRiskLevel(assessment.getRiskLevel());
        dto.setRiskScore(assessment.getRiskScore());
        dto.setRiskFactors(assessment.getRiskFactors());
        dto.setAssessmentDate(assessment.getAssessmentDate());
        dto.setIsFlagged(assessment.getIsFlagged());
        dto.setNotes(assessment.getNotes());

        if (assessment.getTransaction() != null) {
            dto.setTransactionId(assessment.getTransaction().getTransactionId());
            dto.setTransactionAmount(assessment.getTransaction().getAmount());
            dto.setTransactionDescription(assessment.getTransaction().getDescription());
        }

        return dto;
    }
}