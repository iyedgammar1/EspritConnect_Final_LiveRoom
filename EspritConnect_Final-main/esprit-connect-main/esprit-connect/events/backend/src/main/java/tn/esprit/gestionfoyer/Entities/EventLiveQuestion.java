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
@Table(name = "event_live_questions", indexes = @Index(columnList = "session_id"))
public class EventLiveQuestion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "session_id", nullable = false)
    EventLiveSession session;

    Long askerUserId;

    @Column(length = 140)
    String askerEmail;

    @Column(length = 160)
    String askerName;

    @Column(nullable = false, length = 1200)
    String content;

    int votes = 0;
    boolean answered = false;

    @Column(nullable = false)
    LocalDateTime createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
