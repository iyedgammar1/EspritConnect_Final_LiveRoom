package tn.esprit.espritconnect.opportunities.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.espritconnect.auth.repository.UserRepository;
import tn.esprit.espritconnect.opportunities.entity.TalentPoolEntry;
import tn.esprit.espritconnect.opportunities.repository.TalentPoolRepository;

import java.util.List;
import java.util.Map;

/** R-M4 : Talent pool - recruteur garde des candidats pour le futur. */
@Service @RequiredArgsConstructor @Transactional
public class TalentPoolService {

    private final TalentPoolRepository repo;
    private final UserRepository userRepo;

    public TalentPoolEntry add(Long recruiterId, Long candidateId, String comment, String tags) {
        if (repo.existsByRecruiterIdAndCandidateId(recruiterId, candidateId)) {
            throw new IllegalStateException("Ce candidat est deja dans ton talent pool");
        }
        var recruiter = userRepo.findById(recruiterId).orElseThrow();
        var candidate = userRepo.findById(candidateId).orElseThrow();
        return repo.save(TalentPoolEntry.builder()
            .recruiter(recruiter).candidate(candidate)
            .comment(comment).tags(tags)
            .build());
    }

    public void remove(Long recruiterId, Long candidateId) {
        repo.deleteByRecruiterIdAndCandidateId(recruiterId, candidateId);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> list(Long recruiterId) {
        return repo.findByRecruiterIdOrderByAddedAtDesc(recruiterId).stream()
            .map(e -> Map.<String, Object>of(
                "id", e.getId(),
                "candidateId", e.getCandidate().getId(),
                "candidateName", e.getCandidate().getFullName() != null ? e.getCandidate().getFullName() : e.getCandidate().getEmail(),
                "candidateEmail", e.getCandidate().getEmail(),
                "comment", e.getComment() == null ? "" : e.getComment(),
                "tags", e.getTags() == null ? "" : e.getTags(),
                "addedAt", e.getAddedAt()
            )).toList();
    }
}
