package tn.esprit.espritconnect.opportunities.entity;

import jakarta.persistence.*;
import lombok.*;

/**
 * Table de jointure enrichie entre Opportunity et Skill.
 * Porte le flag "required" : skill obligatoire (must-have) vs souhaitee (nice-to-have).
 *
 * UNIQUE (opportunity, skill) : une offre ne peut lister 2 fois la meme skill.
 *
 * Utilise par :
 *  - S-IA2 (match score) : on compare UserSkills vs ces OpportunitySkills
 *  - S-IA5 (gap analysis) : identifie les "required" qui manquent au candidat
 *  - R-IA1 (gen description) : l'IA suggere des skills a tagguer sur l'offre
 */
@Entity
@Table(name = "opportunity_skills",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_opportunity_skill",
        columnNames = {"opportunity_id", "skill_id"}
    ))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class OpportunitySkill {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "opportunity_id", nullable = false)
    private Opportunity opportunity;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "skill_id", nullable = false)
    private Skill skill;

    /** True = must-have, False = nice-to-have. */
    @Column(nullable = false)
    @Builder.Default
    private Boolean required = true;
}
