package tn.esprit.gestionfoyer.Services;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.MultiValueMap;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.util.UriComponentsBuilder;
import tn.esprit.gestionfoyer.DTOs.EventLiveActorRequest;
import tn.esprit.gestionfoyer.DTOs.EventLiveMessageResponse;
import tn.esprit.gestionfoyer.DTOs.EventLiveQuestionResponse;
import tn.esprit.gestionfoyer.DTOs.EventLiveReactionResponse;

import java.io.IOException;
import java.net.URI;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
@RequiredArgsConstructor
public class EventLiveWebSocketHandler extends TextWebSocketHandler {

    private static final String EVENT_ID_ATTR = "eventId";
    private static final String CLIENT_ID_ATTR = "clientId";

    private final ObjectMapper objectMapper;
    private final EventLiveService liveService;

    private final Map<Long, Map<String, WebSocketSession>> sessionsByEvent = new ConcurrentHashMap<>();
    private final Map<Long, Map<String, LiveParticipant>> participantsByEvent = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        LiveParticipant participant = participantFrom(session.getUri());
        if (participant == null || !liveService.canJoin(participant.eventId(), actor(participant))) {
            sendJson(session, Map.of(
                    "type", "error",
                    "message", "Acces live refuse."
            ));
            session.close(CloseStatus.POLICY_VIOLATION);
            return;
        }
        participant = participant.withHost(participant.host() && liveService.canHost(participant.eventId(), actor(participant)));

        session.getAttributes().put(EVENT_ID_ATTR, participant.eventId());
        session.getAttributes().put(CLIENT_ID_ATTR, participant.clientId());
        sessionsByEvent.computeIfAbsent(participant.eventId(), key -> new ConcurrentHashMap<>())
                .put(participant.clientId(), session);
        participantsByEvent.computeIfAbsent(participant.eventId(), key -> new ConcurrentHashMap<>())
                .put(participant.clientId(), participant);

        sendJson(session, Map.of(
                "type", "server-ready",
                "clientId", participant.clientId()
        ));
        broadcastPresence(participant.eventId());
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        LiveParticipant participant = participantFor(session);
        if (participant == null) {
            return;
        }

        try {
            JsonNode json = objectMapper.readTree(message.getPayload());
            String type = text(json, "type");
            switch (type) {
                case "chat" -> handleChat(participant, json);
                case "question" -> handleQuestion(participant, json);
                case "question-vote" -> handleQuestionVote(participant, json);
                case "reaction" -> handleReaction(participant, json);
                case "host-ready", "viewer-ready", "offer", "answer", "ice", "live-ended" ->
                        routeRealtimeMessage(participant, json);
                default -> sendJson(session, Map.of(
                        "type", "error",
                        "message", "Message live inconnu."
                ));
            }
        } catch (Exception ex) {
            sendJson(session, Map.of(
                    "type", "error",
                    "message", ex.getMessage() == null ? "Action live impossible." : ex.getMessage()
            ));
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        removeParticipant(session);
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        removeParticipant(session);
    }

    private void handleChat(LiveParticipant participant, JsonNode json) {
        String content = text(json, "content");
        if (content.isBlank()) {
            return;
        }

        EventLiveMessageResponse saved = liveService.saveChat(participant.eventId(), actor(participant), content);
        broadcast(participant.eventId(), Map.of(
                "type", "chat",
                "item", saved
        ));
    }

    private void handleQuestion(LiveParticipant participant, JsonNode json) {
        String content = text(json, "content");
        if (content.isBlank()) {
            return;
        }

        EventLiveQuestionResponse saved = liveService.saveQuestion(participant.eventId(), actor(participant), content);
        broadcast(participant.eventId(), Map.of(
                "type", "question",
                "item", saved
        ));
    }

    private void handleQuestionVote(LiveParticipant participant, JsonNode json) {
        Long questionId = longValue(json, "questionId");
        if (questionId == null) {
            return;
        }

        EventLiveQuestionResponse saved = liveService.voteQuestion(questionId);
        broadcast(participant.eventId(), Map.of(
                "type", "question-updated",
                "item", saved
        ));
    }

    private void handleReaction(LiveParticipant participant, JsonNode json) {
        String reaction = text(json, "reaction");
        if (reaction.isBlank()) {
            return;
        }

        EventLiveReactionResponse saved = liveService.saveReaction(participant.eventId(), actor(participant), reaction, longValue(json, "messageId"));
        broadcast(participant.eventId(), Map.of(
                "type", "reaction",
                "item", saved
        ));
    }

    private void routeRealtimeMessage(LiveParticipant participant, JsonNode json) {
        String type = text(json, "type");
        if (("host-ready".equals(type) || "offer".equals(type) || "live-ended".equals(type)) && !participant.host()) {
            return;
        }

        String targetId = text(json, "targetId");
        Object payload = json.has("payload") ? objectMapper.convertValue(json.get("payload"), Object.class) : null;

        Map<String, Object> routed = new LinkedHashMap<>();
        routed.put("type", type);
        routed.put("senderId", participant.clientId());
        routed.put("senderName", participant.name());
        routed.put("senderRole", participant.role());
        routed.put("host", participant.host());
        routed.put("targetId", targetId);
        routed.put("payload", payload);

        if (targetId == null || targetId.isBlank()) {
            broadcastExcept(participant.eventId(), participant.clientId(), routed);
        } else {
            sendTo(participant.eventId(), targetId, routed);
        }
    }

    private void broadcastPresence(long eventId) {
        Map<String, LiveParticipant> participants = participantsByEvent.getOrDefault(eventId, Map.of());
        List<Map<String, Object>> list = participants.values().stream()
                .map(participant -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("clientId", participant.clientId());
                    item.put("userId", participant.userId());
                    item.put("email", participant.email());
                    item.put("name", participant.name());
                    item.put("role", participant.role());
                    item.put("host", participant.host());
                    return item;
                })
                .toList();

        broadcast(eventId, Map.of(
                "type", "presence",
                "participants", list
        ));
    }

    private void broadcast(long eventId, Object payload) {
        sessionsByEvent.getOrDefault(eventId, Map.of()).values().forEach(session -> sendQuietly(session, payload));
    }

    private void broadcastExcept(long eventId, String clientId, Object payload) {
        sessionsByEvent.getOrDefault(eventId, Map.of()).entrySet().stream()
                .filter(entry -> !entry.getKey().equals(clientId))
                .forEach(entry -> sendQuietly(entry.getValue(), payload));
    }

    private void sendTo(long eventId, String clientId, Object payload) {
        WebSocketSession target = sessionsByEvent.getOrDefault(eventId, Map.of()).get(clientId);
        if (target != null) {
            sendQuietly(target, payload);
        }
    }

    private void sendQuietly(WebSocketSession session, Object payload) {
        try {
            sendJson(session, payload);
        } catch (IOException ignored) {
            // Broken sockets are cleaned by Spring's close/error callbacks.
        }
    }

    private void sendJson(WebSocketSession session, Object payload) throws IOException {
        if (session == null || !session.isOpen()) {
            return;
        }
        synchronized (session) {
            if (session.isOpen()) {
                session.sendMessage(new TextMessage(objectMapper.writeValueAsString(payload)));
            }
        }
    }

    private LiveParticipant participantFor(WebSocketSession session) {
        Long eventId = attributeLong(session, EVENT_ID_ATTR);
        String clientId = attributeString(session, CLIENT_ID_ATTR);
        if (eventId == null || clientId == null) {
            return null;
        }
        return participantsByEvent.getOrDefault(eventId, Map.of()).get(clientId);
    }

    private void removeParticipant(WebSocketSession session) {
        Long eventId = attributeLong(session, EVENT_ID_ATTR);
        String clientId = attributeString(session, CLIENT_ID_ATTR);
        if (eventId == null || clientId == null) {
            return;
        }

        Map<String, WebSocketSession> eventSessions = sessionsByEvent.get(eventId);
        if (eventSessions != null) {
            eventSessions.remove(clientId);
            if (eventSessions.isEmpty()) {
                sessionsByEvent.remove(eventId);
            }
        }

        Map<String, LiveParticipant> participants = participantsByEvent.get(eventId);
        if (participants != null) {
            participants.remove(clientId);
            if (participants.isEmpty()) {
                participantsByEvent.remove(eventId);
            }
        }

        broadcastPresence(eventId);
    }

    private LiveParticipant participantFrom(URI uri) {
        if (uri == null) {
            return null;
        }

        MultiValueMap<String, String> params = UriComponentsBuilder.fromUri(uri).build().getQueryParams();
        Long eventId = longParam(params, "eventId");
        if (eventId == null) {
            return null;
        }

        String clientId = param(params, "clientId");
        if (clientId == null || clientId.isBlank()) {
            clientId = "live-" + System.nanoTime();
        }

        String email = param(params, "email");
        String name = firstNotBlank(param(params, "fullName"), email, "Utilisateur");
        String role = normalizeRole(param(params, "role"));
        boolean host = Boolean.parseBoolean(firstNotBlank(param(params, "host"), "false"));

        return new LiveParticipant(
                eventId,
                clientId,
                longParam(params, "userId"),
                email,
                name,
                role,
                host
        );
    }

    private EventLiveActorRequest actor(LiveParticipant participant) {
        EventLiveActorRequest actor = new EventLiveActorRequest();
        actor.setUserId(participant.userId());
        actor.setEmail(participant.email());
        actor.setFullName(participant.name());
        actor.setRole(participant.role());
        return actor;
    }

    private String text(JsonNode json, String field) {
        if (json == null || !json.has(field) || json.get(field).isNull()) {
            return "";
        }
        return json.get(field).asText("").trim();
    }

    private Long longValue(JsonNode json, String field) {
        if (json == null || !json.has(field) || json.get(field).isNull()) {
            return null;
        }
        try {
            return json.get(field).asLong();
        } catch (Exception ignored) {
            return null;
        }
    }

    private String param(MultiValueMap<String, String> params, String name) {
        String value = params.getFirst(name);
        return value == null || value.isBlank() ? null : value.trim();
    }

    private Long longParam(MultiValueMap<String, String> params, String name) {
        String value = param(params, name);
        if (value == null) {
            return null;
        }
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private Long attributeLong(WebSocketSession session, String name) {
        Object value = session.getAttributes().get(name);
        return value instanceof Long longValue ? longValue : null;
    }

    private String attributeString(WebSocketSession session, String name) {
        Object value = session.getAttributes().get(name);
        return value instanceof String stringValue ? stringValue : null;
    }

    private String normalizeRole(String role) {
        if (role == null || role.isBlank()) {
            return "STUDENT";
        }
        return role.replace("ROLE_", "").trim().toUpperCase();
    }

    private String firstNotBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value.trim();
            }
        }
        return "";
    }

    private record LiveParticipant(
            long eventId,
            String clientId,
            Long userId,
            String email,
            String name,
            String role,
            boolean host
    ) {
        LiveParticipant withHost(boolean nextHost) {
            return new LiveParticipant(eventId, clientId, userId, email, name, role, nextHost);
        }
    }
}
