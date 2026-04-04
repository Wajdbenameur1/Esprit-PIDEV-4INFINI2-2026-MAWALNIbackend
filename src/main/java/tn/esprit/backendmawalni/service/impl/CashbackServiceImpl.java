package tn.esprit.backendmawalni.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.entities.AccountTransaction;
import tn.esprit.backendmawalni.entities.SupplierCard;
import tn.esprit.backendmawalni.entities.enums.TransactionType;
import tn.esprit.backendmawalni.repository.AccountTransactionRepository;
import tn.esprit.backendmawalni.repository.SupplierCardRepository;
import tn.esprit.backendmawalni.service.ICashbackService;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class CashbackServiceImpl implements ICashbackService {

    private final SupplierCardRepository cardRepo;
    private final AccountTransactionRepository transactionRepo;

    @Override
    public BigDecimal calculateCashbackRate(SupplierCard card, BigDecimal monthlySpend) {
        double base;
        if (monthlySpend.compareTo(new BigDecimal("500")) < 0) base = 0.01;
        else if (monthlySpend.compareTo(new BigDecimal("2000")) < 0) base = 0.02;
        else base = 0.03;

        int score = card.getTrustScore() != null ? card.getTrustScore() : 50;
        double bonus = 0.0;
        if (score >= 80) bonus = 0.005;
        else if (score >= 60) bonus = 0.002;

        return BigDecimal.valueOf(base + bonus).setScale(4, RoundingMode.HALF_UP);
    }

    @Override
    public void applyCashback(AccountTransaction transaction) {
        if (transaction == null || transaction.getSupplierCard() == null) return;

        TransactionType type = transaction.getTransactionType();

        // Vérification directe sans référence à l'enum dans la query
        if (type == null) return;
        String typeName = type.name();
        if (!typeName.equals("PAYMENT") && !typeName.equals("DEBIT")) return;

        SupplierCard card = transaction.getSupplierCard();

        BigDecimal monthlySpend = transactionRepo.sumMonthlySpendByCardId(
                card.getSupplierCardId(),
                LocalDateTime.now().minusDays(30)
        );

        BigDecimal rate = calculateCashbackRate(card, monthlySpend);
        BigDecimal cashback = transaction.getAmount()
                .multiply(rate)
                .setScale(3, RoundingMode.HALF_UP);

        card.setBalance(card.getBalance().add(cashback));

        BigDecimal current = card.getTotalCashbackEarned() != null
                ? card.getTotalCashbackEarned() : BigDecimal.ZERO;
        card.setTotalCashbackEarned(current.add(cashback));

        transaction.setCashbackApplied(cashback);

        cardRepo.save(card);
        transactionRepo.save(transaction);

        log.info("Cashback {} TND appliqué sur carte {} (taux {}%)",
                cashback, card.getCardNumber(),
                rate.multiply(BigDecimal.valueOf(100)));

    }
}