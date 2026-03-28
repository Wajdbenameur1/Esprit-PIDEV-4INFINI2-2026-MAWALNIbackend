package tn.esprit.backendmawalni.controller;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.dto.EarlyWithdrawalRequestDTO;
import tn.esprit.backendmawalni.dto.EarlyWithdrawalResponseDTO;
import tn.esprit.backendmawalni.dto.EarlyWithdrawalAdminResponseDTO;
import tn.esprit.backendmawalni.service.EarlyWithdrawalService;

import java.util.List;

@RestController
@RequestMapping("/early-withdrawals")
@CrossOrigin("*")
public class EarlyWithdrawalController {

    private final EarlyWithdrawalService service;

    public EarlyWithdrawalController(EarlyWithdrawalService service) {
        this.service = service;
    }

    // CREATE (linked to blockedAccount)
    @PostMapping("/add/{blockedAccountId}")
    public EarlyWithdrawalResponseDTO add(@PathVariable Long blockedAccountId,
                                          @Valid @RequestBody EarlyWithdrawalRequestDTO dto) {
        return service.add(blockedAccountId, dto);
    }


    // READ ALL
    @GetMapping("/all")
    public List<EarlyWithdrawalResponseDTO> all() {
        return service.getAll();
    }

    // READ ONE
    @GetMapping("/{id}")
    public EarlyWithdrawalResponseDTO one(@PathVariable Long id) {
        return service.getById(id);
    }

    // READ BY blockedAccount
    @GetMapping("/blocked-account/{blockedAccountId}")
    public EarlyWithdrawalResponseDTO byBlockedAccount(@PathVariable Long blockedAccountId) {
        return service.getByBlockedAccount(blockedAccountId);
    }

    @GetMapping("/admin/all")
    public List<EarlyWithdrawalAdminResponseDTO> allForAdmin() {
        return service.getAllForAdmin();
    }

    // UPDATE
    @PutMapping("/{id}")
    public EarlyWithdrawalResponseDTO update(@PathVariable Long id,
                                             @Valid @RequestBody EarlyWithdrawalRequestDTO dto) {
        return service.update(id, dto);
    }

    // DELETE
    @DeleteMapping("/delete/{id}")
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
