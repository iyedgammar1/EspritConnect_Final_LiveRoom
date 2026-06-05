package tn.esprit.gestionfoyer.Services;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.gestionfoyer.DTOs.EvenementDTO;
import tn.esprit.gestionfoyer.DTOs.EventApprovalRequest;
import tn.esprit.gestionfoyer.Entities.Evenement;
import tn.esprit.gestionfoyer.Entities.EventApprovalStatus;
import tn.esprit.gestionfoyer.Repositories.EvenementRepo;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class EvenementServiceImpl implements IEvenementService {

    private final EvenementRepo evenementRepo;
    private final EventNotificationService notificationService;

    @Override
    @Transactional
    public Evenement addEvenement(EvenementDTO dto) {
        Evenement evenement = new Evenement();
        mapDtoToEntity(dto, evenement);
        evenement.setSubmittedAt(LocalDateTime.now());
        evenement.setApprovalStatus(isAdmin(dto.getCreatorRole()) ? EventApprovalStatus.APPROVED : EventApprovalStatus.PENDING);

        if (evenement.getApprovalStatus() == EventApprovalStatus.APPROVED) {
            evenement.setApprovedAt(LocalDateTime.now());
            evenement.setApprovedByUserId(dto.getCreatorUserId());
        }

        Evenement saved = evenementRepo.save(evenement);
        if (saved.getApprovalStatus() == EventApprovalStatus.PENDING) {
            notificationService.notifyAdminsNewSubmission(saved);
        }
        return saved;
    }

    @Override
    public Evenement updateEvenement(long id, EvenementDTO dto) {
        Evenement evenement = evenementRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Evenement introuvable avec id: " + id));
        mapDtoToEntity(dto, evenement);
        return evenementRepo.save(evenement);
    }

    @Override
    @Transactional
    public void deleteEvenement(long id) {
        notificationService.deleteForEvent(id);
        evenementRepo.deleteById(id);
    }

    @Override
    public Evenement findEvenementById(long id) {
        return evenementRepo.findApprovedOrLegacyById(id, EventApprovalStatus.APPROVED)
                .orElseThrow(() -> new RuntimeException("Evenement introuvable ou en attente d'approbation avec id: " + id));
    }

    @Override
    public List<Evenement> retrieveAllEvenements() {
        return evenementRepo.findApprovedOrLegacy(EventApprovalStatus.APPROVED);
    }

    @Override
    public List<Evenement> retrieveUpcomingEvenements() {
        return evenementRepo.findUpcomingApprovedOrLegacy(LocalDateTime.now(), EventApprovalStatus.APPROVED);
    }

    @Override
    public List<Evenement> retrievePendingEvenements() {
        return evenementRepo.findByApprovalStatusOrderBySubmittedAtDescStartDateAsc(EventApprovalStatus.PENDING);
    }

    @Override
    public List<Evenement> retrievePendingEvenementsForCreator(Long userId, String email) {
        return evenementRepo.findPendingForCreator(EventApprovalStatus.PENDING, userId, blankToNull(email));
    }

    @Override
    public Evenement findEvenementByIdForAdmin(long id) {
        return evenementRepo.findAnyById(id)
                .orElseThrow(() -> new RuntimeException("Evenement introuvable avec id: " + id));
    }

    @Override
    @Transactional
    public Evenement approveEvenement(long id, EventApprovalRequest request) {
        Evenement evenement = evenementRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Evenement introuvable avec id: " + id));
        evenement.setApprovalStatus(EventApprovalStatus.APPROVED);
        evenement.setApprovedAt(LocalDateTime.now());
        if (request != null) {
            evenement.setApprovedByUserId(request.getAdminUserId());
        }

        Evenement saved = evenementRepo.save(evenement);
        notificationService.deleteSubmissionForEvent(saved.getIdEvenement());
        notificationService.notifyAuthorApproved(saved);
        return saved;
    }

    @Override
    @Transactional
    public Evenement rejectEvenement(long id, EventApprovalRequest request) {
        Evenement evenement = evenementRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Evenement introuvable avec id: " + id));
        evenement.setApprovalStatus(EventApprovalStatus.REJECTED);
        Evenement saved = evenementRepo.save(evenement);
        notificationService.deleteSubmissionForEvent(saved.getIdEvenement());
        notificationService.notifyAuthorRejected(saved, request == null ? null : request.getReason());
        return saved;
    }

    private void mapDtoToEntity(EvenementDTO dto, Evenement evenement) {
        evenement.setName(dto.getName());
        evenement.setLocation(dto.getLocation());
        evenement.setLinkUrl(dto.getLinkUrl());
        evenement.setEventExternalId(dto.getEventExternalId());
        evenement.setImageUrl(dto.getImageUrl());
        evenement.setStartDate(dto.getStartDate());
        evenement.setEndDate(dto.getEndDate());
        evenement.setDescription(dto.getDescription());
        evenement.setRegistrationOption(dto.getRegistrationOption());
        evenement.setMaxParticipants(dto.getMaxParticipants());
        evenement.setInviteAudience(dto.isInviteAudience());
        evenement.setCreatorUserId(dto.getCreatorUserId());
        evenement.setCreatorEmail(dto.getCreatorEmail());
        evenement.setCreatorFullName(dto.getCreatorFullName());
        evenement.setCreatorRole(normalizeRole(dto.getCreatorRole()));
    }

    private boolean isAdmin(String role) {
        return "ADMIN".equals(normalizeRole(role));
    }

    private String normalizeRole(String role) {
        if (role == null || role.isBlank()) {
            return "STUDENT";
        }
        return role.replace("ROLE_", "").trim().toUpperCase();
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
