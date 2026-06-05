package tn.esprit.espritconnect.opportunities.entity;

import jakarta.persistence.*;
import lombok.*;
import tn.esprit.espritconnect.auth.entity.User;

import java.time.LocalDateTime;

/** R-M4 : recruteur sauvegarde un candidat dans son "talent pool" pour de futures offres. */
@Entity
@Table(name = "talent_pool",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_talentpool_recruiter_candidate",
        columnNames = {"recruiter_id", "candidate_id"}
    ))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class TalentPoolEntry {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recruiter_id", nullable = false)
    private User recruiter;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "candidate_id", nullable = false)
    private User candidate;

    /** Note libre pour identifier pourquoi on a garde ce candidat. */
    @Column(columnDefinition = "TEXT")
    private String comment;

    @Column(length = 100)
    private String tags;

    @Column(name = "added_at", updatable = false)
    private LocalDateTime addedAt;

    @PrePersist protected void onCreate() { this.addedAt = LocalDateTime.now(); }
}
