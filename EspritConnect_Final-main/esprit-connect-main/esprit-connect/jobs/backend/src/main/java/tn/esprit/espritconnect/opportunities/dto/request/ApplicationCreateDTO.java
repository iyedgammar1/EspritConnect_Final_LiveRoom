package tn.esprit.espritconnect.opportunities.dto.request;

import jakarta.validation.constraints.Size;
import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ApplicationCreateDTO {

    @Size(max = 2000, message = "La lettre de motivation ne peut pas dépasser 2000 caractères")
    private String coverLetter;
}
