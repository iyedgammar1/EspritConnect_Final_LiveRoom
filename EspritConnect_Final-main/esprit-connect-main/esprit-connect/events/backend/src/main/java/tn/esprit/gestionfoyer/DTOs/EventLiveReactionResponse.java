package tn.esprit.gestionfoyer.DTOs;

import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.LocalDateTime;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class EventLiveReactionResponse {
    Long id;
    Long messageId;
    Long senderUserId;
    String senderEmail;
    String senderName;
    String reaction;
    LocalDateTime createdAt;
}
