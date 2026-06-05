package tn.esprit.gestionfoyer.Repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.gestionfoyer.Entities.EventLiveQuestion;

import java.util.List;

public interface EventLiveQuestionRepo extends JpaRepository<EventLiveQuestion, Long> {
    List<EventLiveQuestion> findBySession_IdOrderByVotesDescCreatedAtAsc(Long sessionId);
}
