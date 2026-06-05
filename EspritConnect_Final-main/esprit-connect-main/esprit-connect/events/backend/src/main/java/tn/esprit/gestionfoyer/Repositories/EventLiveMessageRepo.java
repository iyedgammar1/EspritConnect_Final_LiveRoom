package tn.esprit.gestionfoyer.Repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.gestionfoyer.Entities.EventLiveMessage;

import java.util.List;

public interface EventLiveMessageRepo extends JpaRepository<EventLiveMessage, Long> {
    List<EventLiveMessage> findTop80BySession_IdOrderByCreatedAtAsc(Long sessionId);
}
