package tn.esprit.gestionfoyer.Repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.gestionfoyer.Entities.Inscription;
import tn.esprit.gestionfoyer.Entities.RegistrationStatus;

import java.util.List;

public interface InscriptionRepo extends JpaRepository<Inscription, Long> {
    List<Inscription> findByEvenement_IdEvenement(long evenementId);
    List<Inscription> findByEvenement_IdEvenementAndStatus(long evenementId, RegistrationStatus status);
    boolean existsByEmailParticipantAndEvenement_IdEvenement(String email, long evenementId);
    boolean existsByEvenement_IdEvenementAndStatusAndParticipantUserId(long evenementId, RegistrationStatus status, Long userId);
    boolean existsByEvenement_IdEvenementAndStatusAndEmailParticipantIgnoreCase(long evenementId, RegistrationStatus status, String email);
    long countByEvenement_IdEvenementAndStatus(long evenementId, RegistrationStatus status);
}
