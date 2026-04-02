package tn.esprit.backendmawalni.controller;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.dto.ApiResponse;
import tn.esprit.backendmawalni.dto.BlockedAccountRequestDTO;
import tn.esprit.backendmawalni.dto.BlockedAccountResponseDTO;
import tn.esprit.backendmawalni.dto.CardAccountDTO;
import tn.esprit.backendmawalni.entities.enums.AccountStatus;
import tn.esprit.backendmawalni.entities.enums.BlockedAccountStatus;
import tn.esprit.backendmawalni.service.BlockedAccountService;
import tn.esprit.backendmawalni.service.ICardAccountService;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/blocked-accounts")
@CrossOrigin("*")
public class BlockedAccountController {

    private final BlockedAccountService service;

    public BlockedAccountController(BlockedAccountService service) {
        this.service = service;
    }

    // CREATE for current logged-in user
    @PostMapping("/add")
    public BlockedAccountResponseDTO add(@RequestBody BlockedAccountRequestDTO dto,
                                         Authentication authentication) {
        String userEmail = authentication.getName();
        return service.addBlockedAccountForCurrentUser(userEmail, dto);
    }

    // READ ALL
    @GetMapping("/all")
    public List<BlockedAccountResponseDTO> all() {
        try {
            System.out.println("CONTROLLER /api/blocked-accounts/all START");
            List<BlockedAccountResponseDTO> result = service.getAll();
            System.out.println("CONTROLLER /api/blocked-accounts/all SUCCESS");
            return result;
        } catch (Exception e) {
            System.out.println("CONTROLLER ERROR IN /api/blocked-accounts/all");
            e.printStackTrace();
            throw e;
        }
    }

    // READ ONE
    @GetMapping("/{id}")
    public BlockedAccountResponseDTO one(@PathVariable Long id) {
        return service.getById(id);
    }

    // UPDATE (full)
    @PutMapping("/{id}")
    public BlockedAccountResponseDTO update(@PathVariable Long id,
                                            @RequestBody BlockedAccountRequestDTO dto) {
        return service.update(id, dto);
    }

    // UPDATE STATUS
    @PutMapping("/{id}/status")
    public BlockedAccountResponseDTO updateStatus(@PathVariable Long id,
                                                  @RequestParam BlockedAccountStatus status) {
        return service.updateStatus(id, status);
    }

    // DELETE
    @DeleteMapping("/delete/{id}")
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    // READ current logged-in user accounts
    @GetMapping("/my-accounts")
    public List<BlockedAccountResponseDTO> myAccounts(Authentication authentication) {
        String userEmail = authentication.getName();
        return service.getByCurrentUser(userEmail);
    }

    // READ BY USER (admin)
    @GetMapping("/user/{userId}")
    public List<BlockedAccountResponseDTO> byUser(@PathVariable Long userId) {
        return service.getByUser(userId);
    }
}
