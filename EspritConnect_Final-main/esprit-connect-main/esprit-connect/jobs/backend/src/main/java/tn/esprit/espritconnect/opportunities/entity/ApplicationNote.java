package tn.esprit.espritconnect.opportunities.entity;

import jakarta.persistence.*;
import lombok.*;
import tn.esprit.espritconnect.auth.entity.User;

import java.time.LocalDateTime;

/** R-M3 : note privee d'un recruteur sur une candidature (visible que par lui). */
@Entity
@Table(name = "application_notes",
    indexes = @Index(name = "idx_appnote_application", columnList = "application_id"))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ApplicationNote {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id", nullable = false)
    private Application application;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "author_id", nullable = false)
    private User author;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    /** Tag optionnel ("favori", "shortlist", "perdant", "a recontacter"). */
    @Column(length = 40)
    private String tag;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @PrePersist protected void onCreate() { this.createdAt = LocalDateTime.now(); }
}
