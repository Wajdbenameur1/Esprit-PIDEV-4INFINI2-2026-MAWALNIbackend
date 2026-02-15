package tn.esprit.backendmawalni.controller;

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

    // CREATE
    @PostMapping("/add/{userId}")
    public ComplaintResponseDTO addComplaint(@PathVariable Long userId,
                                             @RequestBody ComplaintRequestDTO complaint) {
        return complaintsService.addComplaint(userId, complaint);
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

    // READ BY USER
    @GetMapping("/user/{userId}")
    public List<ComplaintResponseDTO> getComplaintsByUser(@PathVariable Long userId) {
        return complaintsService.getComplaintsByUser(userId);
    }
}
