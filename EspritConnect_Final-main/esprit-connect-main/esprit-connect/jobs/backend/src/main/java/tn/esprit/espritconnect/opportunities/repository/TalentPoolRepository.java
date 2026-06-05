package tn.esprit.espritconnect.opportunities.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.espritconnect.opportunities.entity.TalentPoolEntry;

import java.util.List;

public interface TalentPoolRepository extends JpaRepository<TalentPoolEntry, Long> {
    List<TalentPoolEntry> findByRecruiterIdOrderByAddedAtDesc(Long recruiterId);
    boolean existsByRecruiterIdAndCandidateId(Long recruiterId, Long candidateId);
    void deleteByRecruiterIdAndCandidateId(Long recruiterId, Long candidateId);
}
