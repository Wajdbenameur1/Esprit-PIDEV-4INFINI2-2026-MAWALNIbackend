package tn.esprit.backendmawalni.controller;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.dto.ComplaintRequestDTO;
import tn.esprit.backendmawalni.dto.ComplaintResponseDTO;
import tn.esprit.backendmawalni.entities.enums.ComplaintStatus;
import tn.esprit.backendmawalni.service.ComplaintsService;

import java.util.List;

@RestController
@RequestMapping("/complaints")
@CrossOrigin("*")
public class ComplaintsController {

    private final ComplaintsService complaintsService;

    public ComplaintsController(ComplaintsService complaintsService) {
        this.complaintsService = complaintsService;
    }

    // CREATE for current logged-in user
    @PostMapping("/add")
    public ComplaintResponseDTO addComplaint(@RequestBody ComplaintRequestDTO complaint,
                                             Authentication authentication) {
        String userEmail = authentication.getName();
        return complaintsService.addComplaintForCurrentUser(userEmail, complaint);
    }

    // READ ALL
    @GetMapping("/all")
    public List<ComplaintResponseDTO> getAllComplaints() {
        return complaintsService.getAllComplaints();
    }

    // READ ONE
    @GetMapping("/{id}")
    public ComplaintResponseDTO getComplaintById(@PathVariable Long id) {
        return complaintsService.getComplaintById(id);
    }

    // UPDATE STATUS
    @PutMapping("/{id}/status")
    public ComplaintResponseDTO updateStatus(@PathVariable Long id,
                                             @RequestParam ComplaintStatus status) {
        return complaintsService.updateComplaintStatus(id, status);
    }

    // DELETE
    @DeleteMapping("/delete/{id}")
    public void deleteComplaint(@PathVariable Long id) {
        complaintsService.deleteComplaint(id);
    }

    // READ current logged-in user complaints
    @GetMapping("/my-complaints")
    public List<ComplaintResponseDTO> getMyComplaints(Authentication authentication) {
        String userEmail = authentication.getName();
        return complaintsService.getComplaintsByCurrentUser(userEmail);
    }

    // READ BY USER (admin or old usage)
    @GetMapping("/user/{userId}")
    public List<ComplaintResponseDTO> getComplaintsByUser(@PathVariable Long userId) {
        return complaintsService.getComplaintsByUser(userId);
    }

    @PutMapping("/update/{id}")
    public ComplaintResponseDTO updateComplaint(@PathVariable Long id,
                                                @RequestBody ComplaintRequestDTO complaint,
                                                Authentication authentication) {
        String userEmail = authentication.getName();
        return complaintsService.updateComplaintForCurrentUser(id, userEmail, complaint);
    }
}