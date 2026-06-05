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
@Table(name = "event_live_messages", indexes = @Index(columnList = "session_id"))
public class EventLiveMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "session_id", nullable = false)
    EventLiveSession session;

    Long senderUserId;

    @Column(length = 140)
    String senderEmail;

    @Column(length = 160)
    String senderName;

    @Column(length = 40)
    String senderRole;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    EventLiveMessageType type = EventLiveMessageType.CHAT;

    @Column(nullable = false, length = 1200)
    String content;

    @Column(nullable = false)
    LocalDateTime createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
