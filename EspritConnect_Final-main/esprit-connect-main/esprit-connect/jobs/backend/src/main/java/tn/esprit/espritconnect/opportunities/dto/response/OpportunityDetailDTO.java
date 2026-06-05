package tn.esprit.espritconnect.opportunities.dto.response;

import lombok.*;
import tn.esprit.espritconnect.opportunities.entity.enums.ContractType;
import tn.esprit.espritconnect.opportunities.entity.enums.OpportunityStatus;
import tn.esprit.espritconnect.opportunities.entity.enums.OpportunityType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class OpportunityDetailDTO {

    private Long id;
    private String title;
    private String description;
    private OpportunityType type;
    private ContractType contractType;
    private String location;
    private BigDecimal salary;
    private OpportunityStatus status;
    private LocalDateTime postedAt;
    private LocalDateTime expiresAt;
    private CompanyDTO company;
    private CategoryDTO category;
    private Long postedById;
    private String postedByName;
    private Long applicationsCount;
    private Boolean alreadyApplied;
    private Boolean bookmarked;
    /** A-M4 : true si l'offre est reservee aux alumni. */
    private Boolean alumniOnly;
}
