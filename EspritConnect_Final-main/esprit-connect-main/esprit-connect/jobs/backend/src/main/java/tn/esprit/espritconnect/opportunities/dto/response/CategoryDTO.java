package tn.esprit.espritconnect.opportunities.dto.response;

import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class CategoryDTO {

    private Long id;
    private String name;
    private String description;
}
