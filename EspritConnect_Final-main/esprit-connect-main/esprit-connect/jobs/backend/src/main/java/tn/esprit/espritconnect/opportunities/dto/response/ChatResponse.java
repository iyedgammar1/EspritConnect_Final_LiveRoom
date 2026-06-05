package tn.esprit.espritconnect.opportunities.dto.response;

import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ChatResponse {
    private String reply;
    private boolean mockMode;
}
