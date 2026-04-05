package tn.esprit.backendmawalni.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.dto.CardDashboardDTO;
import tn.esprit.backendmawalni.entities.SupplierCard;
import tn.esprit.backendmawalni.exceptions.ResourceNotFoundException;
import tn.esprit.backendmawalni.repository.AccountTransactionRepository;
import tn.esprit.backendmawalni.repository.SupplierCardRepository;
import tn.esprit.backendmawalni.service.ICashbackService;
import tn.esprit.backendmawalni.service.ITrustScoreService;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/cards")
@RequiredArgsConstructor
@CrossOrigin(origins = "http://localhost:4200")
public class CardDashboardController {

    private final SupplierCardRepository cardRepo;
    private final AccountTransactionRepository transactionRepo;
    private final ICashbackService cashbackService;
    private final ITrustScoreService trustScoreService;

    @GetMapping("/by-account/{accountNumber}/dashboard")
    public ResponseEntity<CardDashboardDTO> getDashboard(
            @PathVariable String accountNumber) {

        SupplierCard card = cardRepo
                .findByCardAccount_AccountNumber(accountNumber)
                .orElseThrow(() ->
                        new ResourceNotFoundException("SupplierCard", "accountNumber", accountNumber));

        int score = card.getTrustScore() != null ? card.getTrustScore() : 50;

        BigDecimal monthlySpend = transactionRepo.sumMonthlySpendByCardId(
                card.getSupplierCardId(),
                LocalDateTime.now().minusDays(30)
        );

        BigDecimal rate            = cashbackService.calculateCashbackRate(card, monthlySpend);
        BigDecimal cashbackMonth   = monthlySpend.multiply(rate);
        BigDecimal nextEstimate    = monthlySpend.add(BigDecimal.valueOf(500)).multiply(rate);

        String raw    = card.getCardNumber();
        String masked = "•••• •••• •••• " + raw.substring(raw.length() - 4);

        CardDashboardDTO dto = CardDashboardDTO.builder()
                .cardNumber(masked)
                .balance(card.getBalance())
                .cardStatus(card.getStatus().name())   // getStatus() pas getCardStatus()
                .expirationDate(card.getExpirationDate())
                .trustScore(score)
                .trustLevel(trustScoreService.getTrustLevel(score))
                .trustBadge(trustScoreService.getTrustBadge(score))
                .totalCashbackEarned(card.getTotalCashbackEarned())
                .cashbackThisMonth(cashbackMonth)
                .currentCashbackRate(
                        rate.multiply(BigDecimal.valueOf(100)).doubleValue())
                .nextCashbackEstimate(nextEstimate)
                .balanceBelowAlert(
                        card.getBalance().compareTo(card.getMinimumBalanceAlert()) < 0)
                .minimumBalanceAlert(card.getMinimumBalanceAlert())
                .build();

        return ResponseEntity.ok(dto);
    }
}