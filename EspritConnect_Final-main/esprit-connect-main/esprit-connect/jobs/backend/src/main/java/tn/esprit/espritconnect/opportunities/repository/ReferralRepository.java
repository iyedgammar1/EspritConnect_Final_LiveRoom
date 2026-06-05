package tn.esprit.espritconnect.opportunities.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.espritconnect.opportunities.entity.Referral;

import java.util.List;

public interface ReferralRepository extends JpaRepository<Referral, Long> {
    List<Referral> findByAlumniId(Long alumniId);
    List<Referral> findByStudentId(Long studentId);
    boolean existsByAlumniIdAndStudentIdAndOpportunityId(Long alumniId, Long studentId, Long oppId);
}
