package tn.esprit.espritconnect.opportunities.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.*;
import tn.esprit.espritconnect.opportunities.entity.enums.ApplicationStatus;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class ApplicationStatusUpdateDTO {

    @NotNull
    private ApplicationStatus status;
}
