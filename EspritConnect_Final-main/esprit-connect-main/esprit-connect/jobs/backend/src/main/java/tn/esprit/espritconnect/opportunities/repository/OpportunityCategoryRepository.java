package tn.esprit.espritconnect.opportunities.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.espritconnect.opportunities.entity.OpportunityCategory;

public interface OpportunityCategoryRepository extends JpaRepository<OpportunityCategory, Long> {

    boolean existsByNameIgnoreCase(String name);
}
