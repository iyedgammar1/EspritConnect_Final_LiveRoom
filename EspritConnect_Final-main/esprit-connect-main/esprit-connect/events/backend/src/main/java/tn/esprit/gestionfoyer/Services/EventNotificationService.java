package tn.esprit.gestionfoyer.Services;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.gestionfoyer.Entities.Evenement;
import tn.esprit.gestionfoyer.Entities.EventApprovalStatus;
import tn.esprit.gestionfoyer.Entities.EventNotification;
import tn.esprit.gestionfoyer.Entities.EventNotificationType;
import tn.esprit.gestionfoyer.Entities.Inscription;
import tn.esprit.gestionfoyer.Repositories.EventNotificationRepo;

import java.util.List;

@Service
@RequiredArgsConstructor
public class EventNotificationService {

    private final EventNotificationRepo notificationRepo;
    private final EventUserLookupService userLookupService;

    public void notifyAdminsNewSubmission(Evenement event) {
        List<EventNotification> notifications = userLookupService.findActiveAdmins().stream()
                .map(admin -> buildNotification(
                        admin.id(),
                        admin.email(),
                        "Nouvel evenement a approuver",
                        "%s a propose l'evenement \"%s\".".formatted(
                                safe(event.getCreatorFullName(), event.getCreatorEmail(), "Un utilisateur"),
                                event.getName()
                        ),
                        EventNotificationType.EVENT_SUBMITTED,
                        event.getIdEvenement()
                ))
                .toList();

        notificationRepo.saveAll(notifications);
    }

    public void notifyAuthorApproved(Evenement event) {
        if (!hasRecipient(event)) {
            return;
        }

        notificationRepo.save(buildNotification(
                event.getCreatorUserId(),
                event.getCreatorEmail(),
                "Evenement accepte",
                "Votre evenement \"%s\" a ete accepte par l'administration et il est maintenant visible par tout le monde."
                        .formatted(event.getName()),
                EventNotificationType.EVENT_APPROVED,
                event.getIdEvenement()
        ));
    }

    public void notifyAuthorRejected(Evenement event, String reason) {
        if (!hasRecipient(event)) {
            return;
        }

        String suffix = reason == null || reason.isBlank() ? "" : " Motif: " + reason;
        notificationRepo.save(buildNotification(
                event.getCreatorUserId(),
                event.getCreatorEmail(),
                "Evenement refuse",
                "Votre evenement \"%s\" a ete refuse par l'administration.%s".formatted(event.getName(), suffix),
                EventNotificationType.EVENT_REJECTED,
                event.getIdEvenement()
        ));
    }

    public void notifyCreatorParticipationRequested(Inscription inscription) {
        Evenement event = inscription.getEvenement();
        if (event == null || !hasRecipient(event)) {
            return;
        }

        notificationRepo.save(buildNotification(
                event.getCreatorUserId(),
                event.getCreatorEmail(),
                "Nouvelle demande de participation",
                "%s veut participer a votre evenement \"%s\".".formatted(
                        participantName(inscription),
                        event.getName()
                ),
                EventNotificationType.PARTICIPATION_REQUESTED,
                event.getIdEvenement()
        ));
    }

    public void notifyParticipantApproved(Inscription inscription) {
        if (!hasParticipantRecipient(inscription)) {
            return;
        }

        notificationRepo.save(buildNotification(
                inscription.getParticipantUserId(),
                inscription.getEmailParticipant(),
                "Participation acceptee",
                "Votre demande de participation a l'evenement \"%s\" a ete acceptee."
                        .formatted(inscription.getEvenement().getName()),
                EventNotificationType.PARTICIPATION_APPROVED,
                inscription.getEvenement().getIdEvenement()
        ));
    }

    public void notifyParticipantRejected(Inscription inscription) {
        if (!hasParticipantRecipient(inscription)) {
            return;
        }

        notificationRepo.save(buildNotification(
                inscription.getParticipantUserId(),
                inscription.getEmailParticipant(),
                "Participation refusee",
                "Votre demande de participation a l'evenement \"%s\" a ete refusee."
                        .formatted(inscription.getEvenement().getName()),
                EventNotificationType.PARTICIPATION_REJECTED,
                inscription.getEvenement().getIdEvenement()
        ));
    }

    public void notifyParticipantsLiveStarted(Evenement event, List<Inscription> participants) {
        if (event == null || participants == null || participants.isEmpty()) {
            return;
        }

        List<EventNotification> notifications = participants.stream()
                .filter(this::hasParticipantRecipient)
                .map(participant -> buildNotification(
                        participant.getParticipantUserId(),
                        participant.getEmailParticipant(),
                        "Live demarre",
                        "Le live de l'evenement \"%s\" vient de commencer.".formatted(event.getName()),
                        EventNotificationType.EVENT_LIVE_STARTED,
                        event.getIdEvenement()
                ))
                .toList();

        notificationRepo.saveAll(notifications);
    }

    @Transactional
    public List<EventNotification> findForRecipient(Long userId, String email) {
        cleanupStaleSubmissionNotifications();
        return notificationRepo.findForRecipient(userId, blankToNull(email));
    }

    @Transactional
    public long countUnreadForRecipient(Long userId, String email) {
        cleanupStaleSubmissionNotifications();
        return notificationRepo.countUnreadForRecipient(userId, blankToNull(email));
    }

    @Transactional
    public void markReadForRecipient(Long userId, String email) {
        List<EventNotification> notifications = findForRecipient(userId, email);
        notifications.forEach(notification -> notification.setReadNotification(true));
        notificationRepo.saveAll(notifications);
    }

    @Transactional
    public void markReadById(Long notificationId) {
        EventNotification notification = notificationRepo.findById(notificationId)
                .orElseThrow(() -> new RuntimeException("Notification introuvable avec id: " + notificationId));
        notification.setReadNotification(true);
        notificationRepo.save(notification);
    }

    @Transactional
    public void deleteById(Long notificationId) {
        if (!notificationRepo.existsById(notificationId)) {
            throw new RuntimeException("Notification introuvable avec id: " + notificationId);
        }
        notificationRepo.deleteById(notificationId);
    }

    @Transactional
    public void deleteForRecipient(Long userId, String email) {
        notificationRepo.deleteForRecipient(userId, blankToNull(email));
    }

    @Transactional
    public void deleteForEvent(Long eventId) {
        notificationRepo.deleteByEventId(eventId);
    }

    @Transactional
    public void deleteSubmissionForEvent(Long eventId) {
        notificationRepo.deleteByEventIdAndType(eventId, EventNotificationType.EVENT_SUBMITTED);
    }

    @Transactional
    public int cleanupStaleSubmissionNotifications() {
        return notificationRepo.deleteStaleSubmissionNotifications(
                EventNotificationType.EVENT_SUBMITTED,
                EventApprovalStatus.PENDING
        );
    }

    private EventNotification buildNotification(
            Long recipientUserId,
            String recipientEmail,
            String title,
            String message,
            EventNotificationType type,
            long eventId
    ) {
        EventNotification notification = new EventNotification();
        notification.setRecipientUserId(recipientUserId);
        notification.setRecipientEmail(recipientEmail);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setType(type);
        notification.setEventId(eventId);
        return notification;
    }

    private boolean hasRecipient(Evenement event) {
        return event.getCreatorUserId() != null || (event.getCreatorEmail() != null && !event.getCreatorEmail().isBlank());
    }

    private boolean hasParticipantRecipient(Inscription inscription) {
        return inscription.getParticipantUserId() != null
                || (inscription.getEmailParticipant() != null && !inscription.getEmailParticipant().isBlank());
    }

    private String participantName(Inscription inscription) {
        if (inscription.getParticipantFullName() != null && !inscription.getParticipantFullName().isBlank()) {
            return inscription.getParticipantFullName();
        }
        String fullName = "%s %s".formatted(
                safe(inscription.getPrenomParticipant(), null, ""),
                safe(inscription.getNomParticipant(), null, "")
        ).trim();
        return fullName.isBlank() ? inscription.getEmailParticipant() : fullName;
    }

    private String safe(String first, String second, String fallback) {
        if (first != null && !first.isBlank()) {
            return first;
        }
        if (second != null && !second.isBlank()) {
            return second;
        }
        return fallback;
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
