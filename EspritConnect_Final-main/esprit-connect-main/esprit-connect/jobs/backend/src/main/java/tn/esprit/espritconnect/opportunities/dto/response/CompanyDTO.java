package tn.esprit.espritconnect.opportunities.dto.response;

import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class CompanyDTO {

    private Long id;
    private String name;
    private String sector;
    private String size;
    private String website;
    private String logoUrl;
    private String description;
    private Boolean verified;
    private Long opportunitiesCount;
}
