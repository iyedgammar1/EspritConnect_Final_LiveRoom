package tn.esprit.gestionfoyer.Services;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.gestionfoyer.DTOs.*;
import tn.esprit.gestionfoyer.Entities.*;
import tn.esprit.gestionfoyer.Repositories.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class EventLiveService {

    private final EvenementRepo evenementRepo;
    private final InscriptionRepo inscriptionRepo;
    private final EventLiveSessionRepo sessionRepo;
    private final EventLiveMessageRepo messageRepo;
    private final EventLiveQuestionRepo questionRepo;
    private final EventLiveReactionRepo reactionRepo;
    private final EventNotificationService notificationService;

    @Transactional(readOnly = true)
    public EventLiveStatusResponse status(long eventId, EventLiveActorRequest actor) {
        Evenement event = findEvent(eventId);
        EventLiveSession session = activeSession(eventId);
        if (session == null) {
            session = latestSession(eventId);
        }
        return buildStatus(event, session, actor, null);
    }

    @Transactional
    public EventLiveStatusResponse start(long eventId, EventLiveActorRequest actor) {
        Evenement event = findEvent(eventId);
        if (!canManage(event, actor)) {
            throw new IllegalArgumentException("Seul l'admin ou le createur peut lancer le live.");
        }
        if (!isApproved(event)) {
            throw new IllegalArgumentException("Le live peut demarrer seulement pour un evenement publie.");
        }
        if (!isLiveDay(event)) {
            throw new IllegalArgumentException("Le live peut demarrer uniquement le jour de l'evenement.");
        }

        EventLiveSession session = activeSession(eventId);
        if (session == null) {
            session = new EventLiveSession();
            session.setEvent(event);
            session.setStatus(EventLiveStatus.LIVE);
            session.setStartedAt(LocalDateTime.now());
            session.setHostUserId(actor == null ? null : actor.getUserId());
            session.setHostEmail(actor == null ? null : actor.getEmail());
            session.setHostFullName(actorName(actor));
            session = sessionRepo.save(session);
            notificationService.notifyParticipantsLiveStarted(event, inscriptionRepo.findByEvenement_IdEvenementAndStatus(eventId, RegistrationStatus.CONFIRMED));
        }

        return buildStatus(event, session, actor, "Live demarre.");
    }

    @Transactional
    public EventLiveStatusResponse end(long eventId, EventLiveActorRequest actor) {
        Evenement event = findEvent(eventId);
        if (!canManage(event, actor)) {
            throw new IllegalArgumentException("Seul l'admin ou le createur peut terminer le live.");
        }

        EventLiveSession session = activeSession(eventId);
        if (session == null) {
            return buildStatus(event, latestSession(eventId), actor, "Aucun live actif.");
        }

        session.setStatus(EventLiveStatus.ENDED);
        session.setEndedAt(LocalDateTime.now());
        session = sessionRepo.save(session);
        return buildStatus(event, session, actor, "Live termine.");
    }

    @Transactional(readOnly = true)
    public List<EventLiveMessageResponse> messages(long eventId) {
        EventLiveSession session = activeSession(eventId);
        if (session == null) {
            session = latestSession(eventId);
        }
        if (session == null) {
            return List.of();
        }
        return messageRepo.findTop80BySession_IdOrderByCreatedAtAsc(session.getId()).stream()
                .map(this::toMessageResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<EventLiveQuestionResponse> questions(long eventId) {
        EventLiveSession session = activeSession(eventId);
        if (session == null) {
            session = latestSession(eventId);
        }
        if (session == null) {
            return List.of();
        }
        return questionRepo.findBySession_IdOrderByVotesDescCreatedAtAsc(session.getId()).stream()
                .map(this::toQuestionResponse)
                .toList();
    }

    @Transactional
    public EventLiveMessageResponse saveChat(long eventId, EventLiveActorRequest actor, String content) {
        EventLiveSession session = requireActiveSession(eventId);
        EventLiveMessage message = new EventLiveMessage();
        message.setSession(session);
        message.setSenderUserId(actor == null ? null : actor.getUserId());
        message.setSenderEmail(actor == null ? null : actor.getEmail());
        message.setSenderName(actorName(actor));
        message.setSenderRole(normalizeRole(actor == null ? null : actor.getRole()));
        message.setType(EventLiveMessageType.CHAT);
        message.setContent(limit(content, 1200));
        return toMessageResponse(messageRepo.save(message));
    }

    @Transactional
    public EventLiveQuestionResponse saveQuestion(long eventId, EventLiveActorRequest actor, String content) {
        EventLiveSession session = requireActiveSession(eventId);
        EventLiveQuestion question = new EventLiveQuestion();
        question.setSession(session);
        question.setAskerUserId(actor == null ? null : actor.getUserId());
        question.setAskerEmail(actor == null ? null : actor.getEmail());
        question.setAskerName(actorName(actor));
        question.setContent(limit(content, 1200));
        return toQuestionResponse(questionRepo.save(question));
    }

    @Transactional
    public EventLiveQuestionResponse voteQuestion(long questionId) {
        EventLiveQuestion question = questionRepo.findById(questionId)
                .orElseThrow(() -> new IllegalArgumentException("Question introuvable."));
        question.setVotes(question.getVotes() + 1);
        return toQuestionResponse(questionRepo.save(question));
    }

    @Transactional
    public EventLiveReactionResponse saveReaction(long eventId, EventLiveActorRequest actor, String reactionValue, Long messageId) {
        EventLiveSession session = requireActiveSession(eventId);
        EventLiveReaction reaction = new EventLiveReaction();
        reaction.setSession(session);
        if (messageId != null) {
            EventLiveMessage message = messageRepo.findById(messageId)
                    .orElseThrow(() -> new IllegalArgumentException("Message live introuvable."));
            if (message.getSession() == null || !message.getSession().getId().equals(session.getId())) {
                throw new IllegalArgumentException("Reaction impossible pour ce message.");
            }
            reaction.setMessage(message);
        }
        reaction.setSenderUserId(actor == null ? null : actor.getUserId());
        reaction.setSenderEmail(actor == null ? null : actor.getEmail());
        reaction.setSenderName(actorName(actor));
        reaction.setReaction(limit(reactionValue, 30));
        return toReactionResponse(reactionRepo.save(reaction));
    }

    public boolean canJoin(long eventId, EventLiveActorRequest actor) {
        return activeSession(eventId) != null;
    }

    public boolean canHost(long eventId, EventLiveActorRequest actor) {
        return canManage(findEvent(eventId), actor);
    }

    private EventLiveStatusResponse buildStatus(Evenement event, EventLiveSession session, EventLiveActorRequest actor, String message) {
        EventLiveStatus status = session == null ? EventLiveStatus.SCHEDULED : session.getStatus();
        EventLiveStatusResponse response = new EventLiveStatusResponse();
        response.setSessionId(session == null ? null : session.getId());
        response.setEventId(event.getIdEvenement());
        response.setStatus(status);
        response.setLiveDay(isLiveDay(event));
        response.setCanStart(canManage(event, actor) && isApproved(event) && isLiveDay(event) && status != EventLiveStatus.LIVE);
        response.setCanJoin(status == EventLiveStatus.LIVE);
        response.setHostFullName(session == null ? null : session.getHostFullName());
        response.setStartedAt(session == null ? null : session.getStartedAt());
        response.setEndedAt(session == null ? null : session.getEndedAt());
        response.setMessage(message);
        return response;
    }

    private EventLiveSession requireActiveSession(long eventId) {
        EventLiveSession session = activeSession(eventId);
        if (session == null) {
            throw new IllegalArgumentException("Aucun live actif pour cet evenement.");
        }
        return session;
    }

    private EventLiveSession activeSession(long eventId) {
        return sessionRepo.findFirstByEvent_IdEvenementAndStatusOrderByStartedAtDesc(eventId, EventLiveStatus.LIVE).orElse(null);
    }

    private EventLiveSession latestSession(long eventId) {
        return sessionRepo.findFirstByEvent_IdEvenementOrderByCreatedAtDesc(eventId).orElse(null);
    }

    private Evenement findEvent(long eventId) {
        return evenementRepo.findAnyById(eventId)
                .orElseThrow(() -> new IllegalArgumentException("Evenement introuvable."));
    }

    private boolean canManage(Evenement event, EventLiveActorRequest actor) {
        if (actor == null) {
            return false;
        }
        if ("ADMIN".equals(normalizeRole(actor.getRole()))) {
            return true;
        }
        Long userId = actor.getUserId();
        String email = blankToNull(actor.getEmail());
        return (userId != null && event.getCreatorUserId() != null && event.getCreatorUserId().equals(userId))
                || (email != null && event.getCreatorEmail() != null && event.getCreatorEmail().equalsIgnoreCase(email));
    }

    private boolean hasConfirmedParticipation(long eventId, EventLiveActorRequest actor) {
        if (actor == null) {
            return false;
        }
        if (actor.getUserId() != null && inscriptionRepo.existsByEvenement_IdEvenementAndStatusAndParticipantUserId(eventId, RegistrationStatus.CONFIRMED, actor.getUserId())) {
            return true;
        }
        String email = blankToNull(actor.getEmail());
        return email != null && inscriptionRepo.existsByEvenement_IdEvenementAndStatusAndEmailParticipantIgnoreCase(eventId, RegistrationStatus.CONFIRMED, email);
    }

    private boolean isApproved(Evenement event) {
        return event.getApprovalStatus() == null || event.getApprovalStatus() == EventApprovalStatus.APPROVED;
    }

    private boolean isLiveDay(Evenement event) {
        LocalDate today = LocalDate.now();
        LocalDate start = event.getStartDate().toLocalDate();
        LocalDate end = event.getEndDate().toLocalDate();
        return !today.isBefore(start) && !today.isAfter(end);
    }

    private EventLiveMessageResponse toMessageResponse(EventLiveMessage message) {
        return new EventLiveMessageResponse(
                message.getId(),
                message.getSenderUserId(),
                message.getSenderEmail(),
                message.getSenderName(),
                message.getSenderRole(),
                message.getType(),
                message.getContent(),
                message.getCreatedAt()
        );
    }

    private EventLiveQuestionResponse toQuestionResponse(EventLiveQuestion question) {
        return new EventLiveQuestionResponse(
                question.getId(),
                question.getAskerUserId(),
                question.getAskerEmail(),
                question.getAskerName(),
                question.getContent(),
                question.getVotes(),
                question.isAnswered(),
                question.getCreatedAt()
        );
    }

    private EventLiveReactionResponse toReactionResponse(EventLiveReaction reaction) {
        return new EventLiveReactionResponse(
                reaction.getId(),
                reaction.getMessage() == null ? null : reaction.getMessage().getId(),
                reaction.getSenderUserId(),
                reaction.getSenderEmail(),
                reaction.getSenderName(),
                reaction.getReaction(),
                reaction.getCreatedAt()
        );
    }

    private String actorName(EventLiveActorRequest actor) {
        if (actor == null) {
            return "Utilisateur";
        }
        if (actor.getFullName() != null && !actor.getFullName().isBlank()) {
            return actor.getFullName();
        }
        if (actor.getEmail() != null && !actor.getEmail().isBlank()) {
            return actor.getEmail();
        }
        return "Utilisateur";
    }

    private String normalizeRole(String role) {
        if (role == null || role.isBlank()) {
            return "STUDENT";
        }
        return role.replace("ROLE_", "").trim().toUpperCase();
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String limit(String value, int max) {
        String clean = value == null ? "" : value.trim();
        if (clean.length() <= max) {
            return clean;
        }
        return clean.substring(0, max);
    }
}
