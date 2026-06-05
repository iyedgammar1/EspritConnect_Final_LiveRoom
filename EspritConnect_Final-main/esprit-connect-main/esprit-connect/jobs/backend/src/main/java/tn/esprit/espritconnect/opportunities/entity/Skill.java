package tn.esprit.espritconnect.opportunities.entity;

import jakarta.persistence.*;
import lombok.*;

/**
 * Competence / Skill referencee par les users (via UserSkill) et les offres (via OpportunitySkill).
 *
 * Le nom est normalise en minuscules pour eviter les doublons type "Java" vs "java".
 * Categorie facultative (e.g. "Language", "Framework", "Tool", "Soft").
 */
@Entity
@Table(name = "skills", indexes = {
    @Index(name = "idx_skill_name", columnList = "name", unique = true),
    @Index(name = "idx_skill_category", columnList = "category")
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Skill {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Nom canonique en minuscules : "java", "spring-boot", "agile". */
    @Column(nullable = false, unique = true, length = 80)
    private String name;

    /** Optionnel : "language", "framework", "tool", "soft", "domain". */
    @Column(length = 40)
    private String category;
}
