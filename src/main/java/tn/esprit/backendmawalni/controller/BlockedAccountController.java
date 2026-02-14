package tn.esprit.backendmawalni.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.entities.BlockedAccount;
import tn.esprit.backendmawalni.entities.enums.BlockedAccountStatus;
import tn.esprit.backendmawalni.service.BlockedAccountService;

import java.util.List;
@RestController
@RequestMapping("/blocked-accounts")
@CrossOrigin("*")
public class BlockedAccountController {
    @Autowired
    private BlockedAccountService service;

    // CREATE
    @PostMapping("/add/{userId}")
    public BlockedAccount add(@PathVariable Long userId, @RequestBody BlockedAccount ba) {
        return service.addBlockedAccount(userId, ba);
    }

    // READ ALL
    @GetMapping("/all")
    public List<BlockedAccount> all() {
        return service.getAll();
    }

    // READ ONE
    @GetMapping("/{id}")
    public BlockedAccount one(@PathVariable Long id) {
        return service.getById(id);
    }

    // UPDATE (full)
    @PutMapping("/{id}")
    public BlockedAccount update(@PathVariable Long id, @RequestBody BlockedAccount ba) {
        return service.update(id, ba);
    }

    // UPDATE STATUS
    @PutMapping("/{id}/status")
    public BlockedAccount updateStatus(@PathVariable Long id,
                                       @RequestParam BlockedAccountStatus status) {
        return service.updateStatus(id, status);
    }

    // DELETE
    @DeleteMapping("/delete/{id}")
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    // READ BY USER
    @GetMapping("/user/{userId}")
    public List<BlockedAccount> byUser(@PathVariable Long userId) {
        return service.getByUser(userId);
    }
}
