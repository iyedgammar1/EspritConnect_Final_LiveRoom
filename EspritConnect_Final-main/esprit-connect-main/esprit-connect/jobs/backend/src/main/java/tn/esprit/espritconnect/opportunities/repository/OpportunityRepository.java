package tn.esprit.espritconnect.opportunities.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import tn.esprit.espritconnect.opportunities.entity.Opportunity;
import tn.esprit.espritconnect.opportunities.entity.enums.OpportunityStatus;

import java.time.LocalDateTime;
import java.util.List;

public interface OpportunityRepository
        extends JpaRepository<Opportunity, Long>, JpaSpecificationExecutor<Opportunity> {

    Page<Opportunity> findByStatus(OpportunityStatus status, Pageable pageable);

    Page<Opportunity> findByPostedById(Long userId, Pageable pageable);

    @Query("SELECT o FROM Opportunity o WHERE o.status = :status AND o.expiresAt < :now")
    List<Opportunity> findExpiredOpenOpportunities(OpportunityStatus status, LocalDateTime now);

    long countByCompanyId(Long companyId);
}
