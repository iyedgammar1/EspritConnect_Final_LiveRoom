package tn.esprit.gestionfoyer.DTOs;

import lombok.*;
import lombok.experimental.FieldDefaults;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class EventApprovalRequest {
    Long adminUserId;
    String adminEmail;
    String adminFullName;
    String reason;
}
