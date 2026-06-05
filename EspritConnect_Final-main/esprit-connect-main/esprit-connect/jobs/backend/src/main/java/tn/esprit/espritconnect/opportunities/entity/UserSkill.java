package tn.esprit.espritconnect.opportunities.entity;

import jakarta.persistence.*;
import lombok.*;
import tn.esprit.espritconnect.auth.entity.User;
import tn.esprit.espritconnect.opportunities.entity.enums.SkillLevel;

/**
 * Table de jointure enrichie entre User et Skill.
 * Porte le niveau de maitrise et l'experience en annees.
 *
 * UNIQUE (user, skill) : un user ne peut avoir 2 fois la meme skill.
 */
@Entity
@Table(name = "user_skills",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_user_skill",
        columnNames = {"user_id", "skill_id"}
    ))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class UserSkill {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "skill_id", nullable = false)
    private Skill skill;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    @Builder.Default
    private SkillLevel level = SkillLevel.INTERMEDIATE;

    /** Annees d'experience sur cette skill (optionnel, 0 si pas precise). */
    @Column(name = "years_experience")
    @Builder.Default
    private Integer yearsExperience = 0;

    /** True si extraite automatiquement par IA depuis le CV. */
    @Column(name = "from_cv_extraction")
    @Builder.Default
    private Boolean fromCvExtraction = false;
}
