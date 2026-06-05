package tn.esprit.espritconnect.opportunities.dto.response;

import lombok.*;
import tn.esprit.espritconnect.opportunities.entity.enums.ContractType;
import tn.esprit.espritconnect.opportunities.entity.enums.OpportunityStatus;
import tn.esprit.espritconnect.opportunities.entity.enums.OpportunityType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class OpportunityListDTO {

    private Long id;
    private String title;
    private OpportunityType type;
    private ContractType contractType;
    private String location;
    private BigDecimal salary;
    private OpportunityStatus status;
    private LocalDateTime postedAt;
    private LocalDateTime expiresAt;
    private String companyName;
    private String companyLogoUrl;
    private Boolean companyVerified;
    private String categoryName;
    private Long applicationsCount;
    /** A-M4 : true si l'offre est reservee aux alumni. */
    private Boolean alumniOnly;
}
