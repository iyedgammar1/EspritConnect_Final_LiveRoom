package tn.esprit.gestionfoyer.DTOs;

import lombok.*;
import lombok.experimental.FieldDefaults;
import tn.esprit.gestionfoyer.Entities.EventLiveStatus;

import java.time.LocalDateTime;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class EventLiveStatusResponse {
    Long sessionId;
    long eventId;
    EventLiveStatus status;
    boolean liveDay;
    boolean canStart;
    boolean canJoin;
    String hostFullName;
    LocalDateTime startedAt;
    LocalDateTime endedAt;
    String message;
}
