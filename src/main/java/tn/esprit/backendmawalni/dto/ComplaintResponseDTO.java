package tn.esprit.backendmawalni.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import tn.esprit.backendmawalni.entities.enums.ComplaintStatus;

import java.time.LocalDateTime;
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ComplaintResponseDTO {
    private Long complaintId;
    private String content;
    private LocalDateTime complaintDate;
    private ComplaintStatus status;
    private Long userId;
    private String userName;
    private String userEmail;
}
