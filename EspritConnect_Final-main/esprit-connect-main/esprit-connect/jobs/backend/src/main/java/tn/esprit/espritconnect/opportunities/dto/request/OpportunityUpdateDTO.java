package tn.esprit.espritconnect.opportunities.dto.request;

import jakarta.validation.constraints.*;
import lombok.*;
import tn.esprit.espritconnect.opportunities.entity.enums.ContractType;
import tn.esprit.espritconnect.opportunities.entity.enums.OpportunityStatus;
import tn.esprit.espritconnect.opportunities.entity.enums.OpportunityType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class OpportunityUpdateDTO {

    @Size(max = 150)
    private String title;

    @Size(min = 50)
    private String description;

    private OpportunityType type;

    private ContractType contractType;

    @Size(max = 100)
    private String location;

    @Positive
    private BigDecimal salary;

    private Long companyId;

    private Long categoryId;

    @Future
    private LocalDateTime expiresAt;

    private OpportunityStatus status;
}
