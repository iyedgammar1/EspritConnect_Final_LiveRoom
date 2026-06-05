package tn.esprit.espritconnect.opportunities.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.espritconnect.opportunities.entity.OpportunitySkill;

import java.util.List;

public interface OpportunitySkillRepository extends JpaRepository<OpportunitySkill, Long> {

    List<OpportunitySkill> findByOpportunityId(Long opportunityId);

    List<OpportunitySkill> findByOpportunityIdAndRequired(Long opportunityId, Boolean required);

    boolean existsByOpportunityIdAndSkillId(Long opportunityId, Long skillId);

    void deleteByOpportunityIdAndSkillId(Long opportunityId, Long skillId);
}
