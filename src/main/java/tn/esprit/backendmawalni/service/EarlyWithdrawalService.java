package tn.esprit.backendmawalni.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.Repository.BlockedAccountRepository;
import tn.esprit.backendmawalni.Repository.EarlyWithdrawalRepository;
import tn.esprit.backendmawalni.entities.BlockedAccount;
import tn.esprit.backendmawalni.entities.EarlyWithdrawal;


import java.time.LocalDateTime;
import java.util.List;
@Service
public class EarlyWithdrawalService {
    @Autowired
    private EarlyWithdrawalRepository repo;

    @Autowired
    private BlockedAccountRepository blockedRepo;

    // CREATE
    public EarlyWithdrawal add(Long blockedAccountId, EarlyWithdrawal ew) {
        BlockedAccount ba = blockedRepo.findById(blockedAccountId)
                .orElseThrow(() -> new RuntimeException("BlockedAccount not found"));

        ew.setBlockedAccount(ba);
        if (ew.getWithdrawalDate() == null) ew.setWithdrawalDate(LocalDateTime.now());

        return repo.save(ew);
    }

    // READ ALL
    public List<EarlyWithdrawal> getAll() {
        return repo.findAll();
    }

    // READ ONE
    public EarlyWithdrawal getById(Long id) {
        return repo.findById(id).orElse(null);
    }

    // READ BY BLOCKED ACCOUNT
    public EarlyWithdrawal getByBlockedAccount(Long blockedAccountId) {
        return repo.findByBlockedAccount_BlockedAccountId(blockedAccountId);
    }

    // UPDATE
    public EarlyWithdrawal update(Long id, EarlyWithdrawal newEw) {
        EarlyWithdrawal ew = repo.findById(id).orElse(null);
        if (ew == null) return null;

        ew.setWithdrawalDate(newEw.getWithdrawalDate());
        ew.setRefundedAmount(newEw.getRefundedAmount());
        ew.setAppliedInterestRate(newEw.getAppliedInterestRate());

        return repo.save(ew);
    }

    // DELETE
    public void delete(Long id) {
        repo.deleteById(id);
    }
}
