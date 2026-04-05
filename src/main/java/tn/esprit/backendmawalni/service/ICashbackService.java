package tn.esprit.backendmawalni.service;

import tn.esprit.backendmawalni.entities.AccountTransaction;
import tn.esprit.backendmawalni.entities.SupplierCard;

import java.math.BigDecimal;

public interface ICashbackService {
    BigDecimal calculateCashbackRate(SupplierCard card, BigDecimal monthlySpend);
    void applyCashback(AccountTransaction transaction);
}