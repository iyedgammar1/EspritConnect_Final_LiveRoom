package tn.esprit.gestionfoyer.DTOs;

import lombok.*;
import lombok.experimental.FieldDefaults;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class EventLiveActorRequest {
    Long userId;
    String email;
    String fullName;
    String role;
}
