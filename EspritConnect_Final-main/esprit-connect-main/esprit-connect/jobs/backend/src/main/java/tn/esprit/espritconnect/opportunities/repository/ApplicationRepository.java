package tn.esprit.espritconnect.opportunities.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.espritconnect.opportunities.entity.Application;

public interface ApplicationRepository extends JpaRepository<Application, Long> {

    Page<Application> findByCandidateId(Long candidateId, Pageable pageable);

    Page<Application> findByOpportunityId(Long opportunityId, Pageable pageable);

    boolean existsByCandidateIdAndOpportunityId(Long candidateId, Long opportunityId);

    long countByOpportunityId(Long opportunityId);
}
