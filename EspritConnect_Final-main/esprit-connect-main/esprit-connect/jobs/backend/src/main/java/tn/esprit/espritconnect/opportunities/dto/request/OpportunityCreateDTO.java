package tn.esprit.espritconnect.opportunities.dto.request;

import jakarta.validation.constraints.*;
import lombok.*;
import tn.esprit.espritconnect.opportunities.entity.enums.ContractType;
import tn.esprit.espritconnect.opportunities.entity.enums.OpportunityType;
import tn.esprit.espritconnect.opportunities.validation.ValidExpirationDate;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class OpportunityCreateDTO {

    @NotBlank(message = "Le titre est obligatoire")
    @Size(max = 150, message = "Le titre ne peut pas dépasser 150 caractères")
    private String title;

    @NotBlank(message = "La description est obligatoire")
    @Size(min = 50, message = "La description doit faire au moins 50 caractères")
    private String description;

    @NotNull(message = "Le type d'opportunité est obligatoire")
    private OpportunityType type;

    private ContractType contractType;

    @Size(max = 100)
    private String location;

    @Positive(message = "Le salaire doit être positif")
    private BigDecimal salary;

    @NotNull(message = "L'entreprise est obligatoire")
    private Long companyId;

    private Long categoryId;

    @NotNull(message = "La date d'expiration est obligatoire")
    @Future(message = "La date d'expiration doit être future")
    @ValidExpirationDate
    private LocalDateTime expiresAt;

    /** A-M4 : si true, offre reservee aux alumni (non visible des STUDENT). */
    private Boolean alumniOnly;
}
