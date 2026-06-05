package tn.esprit.espritconnect.opportunities.dto.response;

import lombok.*;
import tn.esprit.espritconnect.opportunities.entity.enums.SkillLevel;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class UserSkillDTO {

    private Long id;
    private Long skillId;
    private String skillName;
    private String skillCategory;
    private SkillLevel level;
    private Integer yearsExperience;
    private Boolean fromCvExtraction;
}
