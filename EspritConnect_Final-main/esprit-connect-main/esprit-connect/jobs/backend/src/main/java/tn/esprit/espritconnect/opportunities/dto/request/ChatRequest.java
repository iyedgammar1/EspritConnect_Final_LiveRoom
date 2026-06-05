package tn.esprit.espritconnect.opportunities.dto.request;

import jakarta.validation.constraints.*;
import lombok.*;

import java.util.List;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ChatRequest {

    @NotBlank(message = "Le message ne peut pas etre vide")
    @Size(max = 2000)
    private String message;

    /** Historique des echanges precedents (pour conserver le contexte conversationnel). */
    private List<ChatTurn> history;

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class ChatTurn {
        /** "user" ou "assistant" */
        private String role;
        private String content;
    }
}
