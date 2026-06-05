package tn.esprit.espritconnect.opportunities.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.espritconnect.opportunities.entity.ApplicationNote;

import java.util.List;

public interface ApplicationNoteRepository extends JpaRepository<ApplicationNote, Long> {
    List<ApplicationNote> findByApplicationIdAndAuthorIdOrderByCreatedAtDesc(Long applicationId, Long authorId);
}
