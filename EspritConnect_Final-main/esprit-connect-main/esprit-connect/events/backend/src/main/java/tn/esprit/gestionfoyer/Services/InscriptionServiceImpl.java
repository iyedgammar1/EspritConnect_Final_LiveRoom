package tn.esprit.gestionfoyer.Services;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.gestionfoyer.DTOs.InscriptionDTO;
import tn.esprit.gestionfoyer.Entities.Evenement;
import tn.esprit.gestionfoyer.Entities.EventApprovalStatus;
import tn.esprit.gestionfoyer.Entities.Inscription;
import tn.esprit.gestionfoyer.Entities.RegistrationStatus;
import tn.esprit.gestionfoyer.Repositories.EvenementRepo;
import tn.esprit.gestionfoyer.Repositories.InscriptionRepo;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class InscriptionServiceImpl implements IInscriptionService {

    private final InscriptionRepo inscriptionRepo;
    private final EvenementRepo evenementRepo;
    private final EventNotificationService notificationService;

    @Override
    @Transactional
    public Inscription inscrire(InscriptionDTO dto) {
        Evenement evenement = evenementRepo.findApprovedOrLegacyById(dto.getEvenementId(), EventApprovalStatus.APPROVED)
                .orElseThrow(() -> new RuntimeException("Evenement introuvable ou pas encore publie avec id: " + dto.getEvenementId()));

        if (sameEmail(dto.getEmailParticipant(), evenement.getCreatorEmail())) {
            throw new RuntimeException("Le createur de l'evenement ne peut pas demander a participer a son propre evenement.");
        }

        if (inscriptionRepo.existsByEmailParticipantAndEvenement_IdEvenement(
                dto.getEmailParticipant(), dto.getEvenementId())) {
            throw new RuntimeException("Vous avez deja une demande ou une inscription pour cet evenement.");
        }

        Inscription inscription = new Inscription();
        inscription.setNomParticipant(dto.getNomParticipant());
        inscription.setPrenomParticipant(dto.getPrenomParticipant());
        inscription.setEmailParticipant(dto.getEmailParticipant());
        inscription.setParticipantUserId(dto.getParticipantUserId());
        inscription.setParticipantFullName(fullName(dto));
        inscription.setDateInscription(LocalDateTime.now());
        inscription.setStatus(RegistrationStatus.PENDING);
        inscription.setEvenement(evenement);

        Inscription saved = inscriptionRepo.save(inscription);
        notificationService.notifyCreatorParticipationRequested(saved);
        return saved;
    }

    @Override
    public void annulerInscription(long idInscription) {
        inscriptionRepo.deleteById(idInscription);
    }

    @Override
    @Transactional
    public Inscription confirmerInscription(long idInscription) {
        Inscription inscription = inscriptionRepo.findById(idInscription)
                .orElseThrow(() -> new RuntimeException("Inscription introuvable avec id: " + idInscription));

        Evenement evenement = inscription.getEvenement();
        if (evenement.getMaxParticipants() != null) {
            long confirmedCount = inscriptionRepo.countByEvenement_IdEvenementAndStatus(
                    evenement.getIdEvenement(),
                    RegistrationStatus.CONFIRMED
            );
            if (confirmedCount >= evenement.getMaxParticipants()) {
                throw new RuntimeException("L'evenement est complet. Capacite maximale atteinte.");
            }
        }

        inscription.setStatus(RegistrationStatus.CONFIRMED);
        Inscription saved = inscriptionRepo.save(inscription);
        notificationService.notifyParticipantApproved(saved);
        return saved;
    }

    @Override
    @Transactional
    public Inscription refuserInscription(long idInscription) {
        Inscription inscription = inscriptionRepo.findById(idInscription)
                .orElseThrow(() -> new RuntimeException("Inscription introuvable avec id: " + idInscription));
        inscription.setStatus(RegistrationStatus.CANCELLED);
        Inscription saved = inscriptionRepo.save(inscription);
        notificationService.notifyParticipantRejected(saved);
        return saved;
    }

    @Override
    public List<Inscription> getInscriptionsByEvenement(long evenementId) {
        return inscriptionRepo.findByEvenement_IdEvenement(evenementId);
    }

    @Override
    public List<Inscription> retrieveAllInscriptions() {
        return inscriptionRepo.findAll();
    }

    private String fullName(InscriptionDTO dto) {
        if (dto.getParticipantFullName() != null && !dto.getParticipantFullName().isBlank()) {
            return dto.getParticipantFullName();
        }
        return "%s %s".formatted(dto.getPrenomParticipant(), dto.getNomParticipant()).trim();
    }

    private boolean sameEmail(String first, String second) {
        return first != null && second != null && first.equalsIgnoreCase(second);
    }
}
