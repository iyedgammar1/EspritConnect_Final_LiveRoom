package tn.esprit.espritconnect.opportunities.entity;

import jakarta.persistence.*;
import lombok.*;
import tn.esprit.espritconnect.auth.entity.User;

import java.time.LocalDateTime;

/** A-M3 : un alumni recommande un etudiant pour une opportunite. */
@Entity
@Table(name = "alumni_referrals",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_referral_alumni_student_opp",
        columnNames = {"alumni_id", "student_id", "opportunity_id"}
    ),
    indexes = {
        @Index(name = "idx_referral_alumni", columnList = "alumni_id"),
        @Index(name = "idx_referral_student", columnList = "student_id")
    })
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Referral {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "alumni_id", nullable = false)
    private User alumni;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "opportunity_id", nullable = false)
    private Opportunity opportunity;

    @Column(columnDefinition = "TEXT")
    private String message;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() { this.createdAt = LocalDateTime.now(); }
}
