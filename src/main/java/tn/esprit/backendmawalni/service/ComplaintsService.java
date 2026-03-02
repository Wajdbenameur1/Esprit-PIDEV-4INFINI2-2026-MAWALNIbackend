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
                .build();
    }

    // ✅ CREATE (DTO in -> DTO out)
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

    // ✅ READ ALL
    public List<ComplaintResponseDTO> getAllComplaints() {
        return complaintRepository.findAll()
                .stream()
                .map(this::toDTO)
                .toList();
    }

    // ✅ READ ONE
    public ComplaintResponseDTO getComplaintById(Long id) {
        return complaintRepository.findById(id)
                .map(this::toDTO)
                .orElse(null);
    }

    // ✅ UPDATE STATUS
    public ComplaintResponseDTO updateComplaintStatus(Long id, ComplaintStatus status) {
        Complaints complaint = complaintRepository.findById(id).orElse(null);
        if (complaint == null) return null;

        complaint.setStatus(status);
        return toDTO(complaintRepository.save(complaint));
    }

    // ✅ DELETE
    public void deleteComplaint(Long id) {
        complaintRepository.deleteById(id);
    }

    // ✅ READ BY USER
    public List<ComplaintResponseDTO> getComplaintsByUser(Long userId) {
        return complaintRepository.findByUser_UserId(userId)
                .stream()
                .map(this::toDTO)
                .toList();
    }

    public static interface IAccountTransactionService {

        // Create
        AccountTransactionDTO createTransaction(AccountTransactionDTO transactionDTO);

        // Read
        AccountTransactionDTO getTransactionById(Long id);
        List<AccountTransactionDTO> getAllTransactions();
        List<AccountTransactionDTO> getTransactionsBySupplierCard(Long supplierCardId);
        List<AccountTransactionDTO> getTransactionsByType(TransactionType type);
        List<AccountTransactionDTO> getTransactionsByDateRange(LocalDateTime startDate, LocalDateTime endDate);

        // Update
        AccountTransactionDTO updateTransaction(Long id, AccountTransactionDTO transactionDTO);

        // Delete
        void deleteTransaction(Long id);
    }
}
