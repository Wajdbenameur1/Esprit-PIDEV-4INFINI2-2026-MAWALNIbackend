package tn.esprit.backendmawalni.controller;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.dto.BlockedAccountRequestDTO;
import tn.esprit.backendmawalni.dto.BlockedAccountResponseDTO;
import tn.esprit.backendmawalni.entities.enums.BlockedAccountStatus;
import tn.esprit.backendmawalni.service.BlockedAccountService;

import java.util.List;

@RestController
@RequestMapping("/api/blocked-accounts")
@CrossOrigin("*")
public class BlockedAccountController {

    private final BlockedAccountService service;

    public BlockedAccountController(BlockedAccountService service) {
        this.service = service;
    }

    @PostMapping("/add")
    public BlockedAccountResponseDTO add(@RequestBody BlockedAccountRequestDTO dto,
                                         Authentication authentication) {
        String userEmail = authentication.getName();
        return service.addBlockedAccountForCurrentUser(userEmail, dto);
    }

    @GetMapping("/all")
    public List<BlockedAccountResponseDTO> all() {
        return service.getAll();
    }

    @GetMapping("/{id}")
    public BlockedAccountResponseDTO one(@PathVariable Long id) {
        return service.getById(id);
    }

    @PutMapping("/{id}")
    public BlockedAccountResponseDTO update(@PathVariable Long id,
                                            @RequestBody BlockedAccountRequestDTO dto) {
        return service.update(id, dto);
    }

    @PutMapping("/{id}/status")
    public BlockedAccountResponseDTO updateStatus(@PathVariable Long id,
                                                  @RequestParam BlockedAccountStatus status) {
        return service.updateStatus(id, status);
    }

    @DeleteMapping("/delete/{id}")
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    @GetMapping("/my-accounts")
    public List<BlockedAccountResponseDTO> myAccounts(Authentication authentication) {
        String userEmail = authentication.getName();
        return service.getByCurrentUser(userEmail);
    }

    @GetMapping("/user/{userId}")
    public List<BlockedAccountResponseDTO> byUser(@PathVariable Long userId) {
        return service.getByUser(userId);
    }
    @GetMapping("/test-tmm")
    public Double testTmm() {
        return service.getCurrentTmmForTest();
    }
}