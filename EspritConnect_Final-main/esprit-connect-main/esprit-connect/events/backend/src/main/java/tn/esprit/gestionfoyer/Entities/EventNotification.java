package tn.esprit.gestionfoyer.Entities;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.LocalDateTime;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Entity
@Table(name = "event_notifications")
public class EventNotification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    Long recipientUserId;

    @Column(length = 140)
    String recipientEmail;

    @Column(nullable = false, length = 160)
    String title;

    @Column(nullable = false, length = 1200)
    String message;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    EventNotificationType type;

    Long eventId;

    @Column(nullable = false)
    boolean readNotification = false;

    @Column(nullable = false)
    LocalDateTime createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
