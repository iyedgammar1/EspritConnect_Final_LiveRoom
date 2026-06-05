package tn.esprit.espritconnect.opportunities.dto.request;

import jakarta.validation.constraints.*;
import lombok.*;
import tn.esprit.espritconnect.opportunities.entity.enums.SkillLevel;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class UserSkillRequest {

    @NotBlank(message = "Le nom de la skill est obligatoire")
    @Size(max = 80, message = "Nom trop long")
    private String skillName;

    /** Optionnel - "language", "framework", "tool", "soft". */
    @Size(max = 40)
    private String category;

    @NotNull
    private SkillLevel level;

    @PositiveOrZero
    @Max(value = 50, message = "Annees d'experience irrealiste")
    @Builder.Default
    private Integer yearsExperience = 0;
}
