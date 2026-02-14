package tn.esprit.backendmawalni.dto;

import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

@Getter
@Setter
public class ProjectRequestDTO {

    private String projectName;
    private String status;
    private Double calculatedMaxAmount;
    private LocalDateTime requestDate;
    private LocalDateTime decisionDate;
    private Boolean clientConfirmation;
    private String adminComment;
    private String dynamicFields;
    private Long creditPackId;

}
