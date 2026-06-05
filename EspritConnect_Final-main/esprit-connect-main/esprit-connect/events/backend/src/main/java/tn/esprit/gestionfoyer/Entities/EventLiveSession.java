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
@Table(name = "event_live_sessions", indexes = @Index(columnList = "event_id"))
public class EventLiveSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "event_id", nullable = false)
    Evenement event;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    EventLiveStatus status = EventLiveStatus.SCHEDULED;

    Long hostUserId;

    @Column(length = 140)
    String hostEmail;

    @Column(length = 160)
    String hostFullName;

    @Column(nullable = false)
    LocalDateTime createdAt;

    LocalDateTime startedAt;
    LocalDateTime endedAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
