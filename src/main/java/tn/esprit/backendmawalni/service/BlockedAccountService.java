package tn.esprit.backendmawalni.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.entities.BlockedAccount;
import tn.esprit.backendmawalni.entities.User;
import tn.esprit.backendmawalni.entities.enums.BlockedAccountStatus;
import tn.esprit.backendmawalni.repository.BlockedAccountRepository;
import tn.esprit.backendmawalni.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.List;
@Service
public class BlockedAccountService {
    @Autowired
    private BlockedAccountRepository blockedAccountRepository;

    @Autowired
    private UserRepository userRepository;

    // CREATE
    public BlockedAccount addBlockedAccount(Long userId, BlockedAccount ba) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        ba.setUser(user);


        if (ba.getStartDate() == null) ba.setStartDate(LocalDateTime.now());
        if (ba.getStatus() == null) ba.setStatus(BlockedAccountStatus.ACTIVE);


        if (ba.getDurationMonths() != null && ba.getStartDate() != null && ba.getEndDate() == null) {
            ba.setEndDate(ba.getStartDate().plusMonths(ba.getDurationMonths()));
        }

        return blockedAccountRepository.save(ba);
    }

    // READ ALL
    public List<BlockedAccount> getAll() {
        return blockedAccountRepository.findAll();
    }

    // READ ONE
    public BlockedAccount getById(Long id) {
        return blockedAccountRepository.findById(id).orElse(null);
    }

    // UPDATE (full update)
    public BlockedAccount update(Long id, BlockedAccount newBa) {
        BlockedAccount ba = blockedAccountRepository.findById(id).orElse(null);
        if (ba == null) return null;

        ba.setAmount(newBa.getAmount());
        ba.setDurationMonths(newBa.getDurationMonths());
        ba.setInterestRate(newBa.getInterestRate());
        ba.setStartDate(newBa.getStartDate());
        ba.setEndDate(newBa.getEndDate());
        ba.setStatus(newBa.getStatus());

        return blockedAccountRepository.save(ba);
    }


    public BlockedAccount updateStatus(Long id, BlockedAccountStatus status) {
        BlockedAccount ba = blockedAccountRepository.findById(id).orElse(null);
        if (ba == null) return null;

        ba.setStatus(status);
        return blockedAccountRepository.save(ba);
    }

    // DELETE
    public void delete(Long id) {
        blockedAccountRepository.deleteById(id);
    }

    // READ BY USER
    public List<BlockedAccount> getByUser(Long userId) {
        return blockedAccountRepository.findByUser_UserId(userId);
    }
}
