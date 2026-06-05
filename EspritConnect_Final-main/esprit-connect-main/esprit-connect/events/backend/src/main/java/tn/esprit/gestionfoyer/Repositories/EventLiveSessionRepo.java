package tn.esprit.gestionfoyer.Repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.gestionfoyer.Entities.EventLiveSession;
import tn.esprit.gestionfoyer.Entities.EventLiveStatus;

import java.util.Optional;

public interface EventLiveSessionRepo extends JpaRepository<EventLiveSession, Long> {
    Optional<EventLiveSession> findFirstByEvent_IdEvenementAndStatusOrderByStartedAtDesc(long eventId, EventLiveStatus status);
    Optional<EventLiveSession> findFirstByEvent_IdEvenementOrderByCreatedAtDesc(long eventId);
}
