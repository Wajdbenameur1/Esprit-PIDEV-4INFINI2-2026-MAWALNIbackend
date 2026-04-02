package tn.esprit.backendmawalni.service;

import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.dto.AccountTransactionDTO;
import tn.esprit.backendmawalni.dto.ComplaintRequestDTO;
import tn.esprit.backendmawalni.dto.ComplaintResponseDTO;
import tn.esprit.backendmawalni.entities.Complaints;
import tn.esprit.backendmawalni.entities.User;
import tn.esprit.backendmawalni.entities.enums.ComplaintStatus;
import tn.esprit.backendmawalni.entities.enums.TransactionType;
import tn.esprit.backendmawalni.repository.ComplaintRepository;
import tn.esprit.backendmawalni.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ComplaintsService {

    private final ComplaintRepository complaintRepository;
    private final UserRepository userRepository;

    public ComplaintsService(ComplaintRepository complaintRepository,
                             UserRepository userRepository) {
        this.complaintRepository = complaintRepository;
        this.userRepository = userRepository;
    }

    private ComplaintResponseDTO toDTO(Complaints c) {
        return ComplaintResponseDTO.builder()
                .complaintId(c.getComplaintId())
                .content(c.getContent())
                .complaintDate(c.getComplaintDate())
                .status(c.getStatus())
                .userId(c.getUser() != null ? c.getUser().getUserId() : null)
                .userName(c.getUser() != null ? c.getUser().getName() : null)
                .userEmail(c.getUser() != null ? c.getUser().getEmail() : null)
                .build();
    }

    // CREATE by current logged-in user
    public ComplaintResponseDTO addComplaintForCurrentUser(String userEmail, ComplaintRequestDTO dto) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new IllegalArgumentException("User not found with email: " + userEmail));

        Complaints complaint = new Complaints();
        complaint.setUser(user);
        complaint.setContent(dto.getContent());
        complaint.setComplaintDate(LocalDateTime.now());
        complaint.setStatus(ComplaintStatus.PENDING);

        return toDTO(complaintRepository.save(complaint));
    }

    // OLD CREATE (optional, keep it if needed elsewhere)
    public ComplaintResponseDTO addComplaint(Long userId, ComplaintRequestDTO dto) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        Complaints complaint = new Complaints();
        complaint.setUser(user);
        complaint.setContent(dto.getContent());
        complaint.setComplaintDate(LocalDateTime.now());
        complaint.setStatus(ComplaintStatus.PENDING);

        return toDTO(complaintRepository.save(complaint));
    }

    // READ ALL
    public List<ComplaintResponseDTO> getAllComplaints() {
        return complaintRepository.findAll()
                .stream()
                .map(this::toDTO)
                .toList();
    }

    // READ ONE
    public ComplaintResponseDTO getComplaintById(Long id) {
        return complaintRepository.findById(id)
                .map(this::toDTO)
                .orElse(null);
    }

    // UPDATE STATUS
    public ComplaintResponseDTO updateComplaintStatus(Long id, ComplaintStatus status) {
        Complaints complaint = complaintRepository.findById(id).orElse(null);
        if (complaint == null) return null;

        complaint.setStatus(status);
        return toDTO(complaintRepository.save(complaint));
    }

    // DELETE
    public void deleteComplaint(Long id) {
        complaintRepository.deleteById(id);
    }

    // READ BY USER
    public List<ComplaintResponseDTO> getComplaintsByUser(Long userId) {
        return complaintRepository.findByUser_UserId(userId)
                .stream()
                .map(this::toDTO)
                .toList();
    }

    // READ current logged-in user complaints
    public List<ComplaintResponseDTO> getComplaintsByCurrentUser(String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new IllegalArgumentException("User not found with email: " + userEmail));

        return complaintRepository.findByUser_UserId(user.getUserId())
                .stream()
                .map(this::toDTO)
                .toList();
    }

    public ComplaintResponseDTO updateComplaintForCurrentUser(Long id, String userEmail, ComplaintRequestDTO dto) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new IllegalArgumentException("User not found with email: " + userEmail));

        Complaints complaint = complaintRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Complaint not found"));

        if (complaint.getUser() == null || !complaint.getUser().getUserId().equals(user.getUserId())) {
            throw new IllegalArgumentException("You are not allowed to update this complaint");
        }

        complaint.setContent(dto.getContent());
        return toDTO(complaintRepository.save(complaint));
    }
}
