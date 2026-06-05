package tn.esprit.espritconnect.opportunities.dto.request;

import lombok.*;
import tn.esprit.espritconnect.opportunities.entity.enums.ContractType;
import tn.esprit.espritconnect.opportunities.entity.enums.OpportunityType;

import java.math.BigDecimal;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class OpportunitySearchDTO {

    private String keyword;
    private OpportunityType type;
    private ContractType contractType;
    private String location;
    private Long companyId;
    private Long categoryId;
    private BigDecimal minSalary;
    private BigDecimal maxSalary;
}
