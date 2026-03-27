package tn.esprit.backendmawalni.controller;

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

    // CREATE
    @PostMapping("/add/{userId}")
    public BlockedAccountResponseDTO add(@PathVariable Long userId,
                                         @RequestBody BlockedAccountRequestDTO dto) {
        return service.addBlockedAccount(userId, dto);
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

    // READ BY USER
    @GetMapping("/user/{userId}")
    public List<BlockedAccountResponseDTO> byUser(@PathVariable Long userId) {
        return service.getByUser(userId);
    }
}
