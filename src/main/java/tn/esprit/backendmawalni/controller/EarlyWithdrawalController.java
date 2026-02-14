package tn.esprit.backendmawalni.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.entities.EarlyWithdrawal;
import tn.esprit.backendmawalni.service.EarlyWithdrawalService;

import java.util.List;
@RestController
@RequestMapping("/early-withdrawals")
@CrossOrigin("*")
public class EarlyWithdrawalController {
    @Autowired
    private EarlyWithdrawalService service;

    // CREATE (linked to blockedAccount)
    @PostMapping("/add/{blockedAccountId}")
    public EarlyWithdrawal add(@PathVariable Long blockedAccountId,
                               @RequestBody EarlyWithdrawal ew) {
        return service.add(blockedAccountId, ew);
    }

    // READ ALL
    @GetMapping("/all")
    public List<EarlyWithdrawal> all() {
        return service.getAll();
    }

    // READ ONE
    @GetMapping("/{id}")
    public EarlyWithdrawal one(@PathVariable Long id) {
        return service.getById(id);
    }

    // READ BY blockedAccount
    @GetMapping("/blocked-account/{blockedAccountId}")
    public EarlyWithdrawal byBlockedAccount(@PathVariable Long blockedAccountId) {
        return service.getByBlockedAccount(blockedAccountId);
    }

    // UPDATE
    @PutMapping("/{id}")
    public EarlyWithdrawal update(@PathVariable Long id, @RequestBody EarlyWithdrawal ew) {
        return service.update(id, ew);
    }

    // DELETE
    @DeleteMapping("/delete/{id}")
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
