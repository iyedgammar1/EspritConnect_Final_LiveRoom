package tn.esprit.espritconnect.opportunities.dto.response;

import lombok.*;

import java.time.LocalDateTime;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class BookmarkDTO {

    private Long id;
    private Long userId;
    private Long opportunityId;
    private String opportunityTitle;
    private LocalDateTime savedAt;
}
