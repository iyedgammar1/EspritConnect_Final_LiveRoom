package tn.esprit.espritconnect.opportunities.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.espritconnect.opportunities.entity.Skill;

import java.util.List;
import java.util.Optional;

public interface SkillRepository extends JpaRepository<Skill, Long> {

    /** Recherche par nom canonique (toujours en minuscules). */
    Optional<Skill> findByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCase(String name);

    /** Pour l'autocomplete frontend ("ja" -> Java, JavaScript...). */
    List<Skill> findTop20ByNameStartingWithIgnoreCaseOrderByName(String prefix);
}
