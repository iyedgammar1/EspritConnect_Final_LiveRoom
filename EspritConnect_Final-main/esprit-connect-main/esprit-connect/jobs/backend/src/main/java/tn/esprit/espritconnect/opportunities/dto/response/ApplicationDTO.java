package tn.esprit.espritconnect.opportunities.dto.response;

import lombok.*;
import tn.esprit.espritconnect.opportunities.entity.enums.ApplicationStatus;

import java.time.LocalDateTime;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ApplicationDTO {

    private Long id;
    private Long opportunityId;
    private String opportunityTitle;
    private Long candidateId;
    private String candidateName;
    private String cvUrl;
    private String coverLetter;
    private ApplicationStatus status;
    private LocalDateTime submittedAt;
    private LocalDateTime updatedAt;
}
