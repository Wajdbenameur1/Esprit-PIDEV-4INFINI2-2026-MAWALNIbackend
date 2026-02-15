package tn.esprit.backendmawalni.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.Repository.ComplaintRepository;
import tn.esprit.backendmawalni.Repository.UserRepository;
import tn.esprit.backendmawalni.entities.Complaints;
import tn.esprit.backendmawalni.entities.User;
import tn.esprit.backendmawalni.entities.enums.ComplaintStatus;


import java.time.LocalDateTime;
import java.util.List;
@Service
public class ComplaintsService {
    @Autowired
    private ComplaintRepository complaintRepository;

    @Autowired
    private UserRepository userRepository;

    // CREATE
    public Complaints addComplaint(Long userId, Complaints complaint) {
        User user = userRepository.findById(userId).orElseThrow(() -> new RuntimeException("User not found"));

        complaint.setUser(user);
        complaint.setComplaintDate(LocalDateTime.now());
        complaint.setStatus(ComplaintStatus.PENDING);

        return complaintRepository.save(complaint);
    }

    // READ ALL
    public List<Complaints> getAllComplaints() {
        return complaintRepository.findAll();
    }

    // READ ONE
    public Complaints getComplaintById(Long id) {
        return complaintRepository.findById(id).orElse(null);
    }

    // UPDATE STATUS
    public Complaints updateComplaintStatus(Long id, ComplaintStatus status) {
        Complaints complaint = complaintRepository.findById(id).orElse(null);
        if (complaint != null) {
            complaint.setStatus(status);
            return complaintRepository.save(complaint);
        }
        return null;
    }

    // DELETE
    public void deleteComplaint(Long id) {
        complaintRepository.deleteById(id);
    }

    // READ BY USER
    public List<Complaints> getComplaintsByUser(Long userId) {
        return complaintRepository.findByUser_UserId(userId);
    }
}
