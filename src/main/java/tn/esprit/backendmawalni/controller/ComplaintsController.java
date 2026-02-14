package tn.esprit.backendmawalni.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.entities.Complaints;
import tn.esprit.backendmawalni.entities.enums.ComplaintStatus;
import tn.esprit.backendmawalni.service.ComplaintsService;

import java.util.List;

@RestController
@RequestMapping("/complaints")
@CrossOrigin("*")

public class ComplaintsController {
    @Autowired
    private ComplaintsService complaintsService;

    // CREATE
    @PostMapping("/add/{userId}")
    public Complaints addComplaint(
            @PathVariable Long userId,
            @RequestBody Complaints complaint) {
        return complaintsService.addComplaint(userId, complaint);
    }

    // READ ALL
    @GetMapping("/all")
    public List<Complaints> getAllComplaints() {
        return complaintsService.getAllComplaints();
    }

    // READ ONE
    @GetMapping("/{id}")
    public Complaints getComplaintById(@PathVariable Long id) {
        return complaintsService.getComplaintById(id);
    }

    // UPDATE STATUS
    @PutMapping("/{id}/status")
    public Complaints updateStatus(
            @PathVariable Long id,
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
    public List<Complaints> getComplaintsByUser(@PathVariable Long userId) {
        return complaintsService.getComplaintsByUser(userId);
    }
}
