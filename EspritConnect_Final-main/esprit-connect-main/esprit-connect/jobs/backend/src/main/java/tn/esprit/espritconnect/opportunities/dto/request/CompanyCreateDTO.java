package tn.esprit.espritconnect.opportunities.dto.request;

import jakarta.validation.constraints.*;
import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class CompanyCreateDTO {

    @NotBlank
    @Size(max = 150)
    private String name;

    @Size(max = 100)
    private String sector;

    @Size(max = 50)
    private String size;

    @Pattern(regexp = "^(https?://).*", message = "URL invalide")
    private String website;

    @Size(max = 1000)
    private String description;
}
