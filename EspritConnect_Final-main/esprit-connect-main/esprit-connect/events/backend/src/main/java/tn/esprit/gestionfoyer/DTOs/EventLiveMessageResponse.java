package tn.esprit.gestionfoyer.DTOs;

import lombok.*;
import lombok.experimental.FieldDefaults;
import tn.esprit.gestionfoyer.Entities.EventLiveMessageType;

import java.time.LocalDateTime;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class EventLiveMessageResponse {
    Long id;
    Long senderUserId;
    String senderEmail;
    String senderName;
    String senderRole;
    EventLiveMessageType type;
    String content;
    LocalDateTime createdAt;
}
