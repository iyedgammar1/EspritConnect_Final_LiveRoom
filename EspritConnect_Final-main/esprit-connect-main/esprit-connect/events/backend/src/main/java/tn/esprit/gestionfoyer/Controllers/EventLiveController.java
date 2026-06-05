package tn.esprit.gestionfoyer.Controllers;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import tn.esprit.gestionfoyer.DTOs.*;
import tn.esprit.gestionfoyer.Services.EventLiveService;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/evenements/{eventId}/live")
public class EventLiveController {

    private final EventLiveService liveService;

    @GetMapping("/status")
    public EventLiveStatusResponse status(
            @PathVariable long eventId,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String email,
            @RequestParam(required = false) String fullName,
            @RequestParam(required = false) String role
    ) {
        return liveService.status(eventId, actor(userId, email, fullName, role));
    }

    @PostMapping("/start")
    public EventLiveStatusResponse start(@PathVariable long eventId, @RequestBody EventLiveActorRequest request) {
        return liveService.start(eventId, request);
    }

    @PostMapping("/end")
    public EventLiveStatusResponse end(@PathVariable long eventId, @RequestBody EventLiveActorRequest request) {
        return liveService.end(eventId, request);
    }

    @GetMapping("/messages")
    public List<EventLiveMessageResponse> messages(@PathVariable long eventId) {
        return liveService.messages(eventId);
    }

    @GetMapping("/questions")
    public List<EventLiveQuestionResponse> questions(@PathVariable long eventId) {
        return liveService.questions(eventId);
    }

    private EventLiveActorRequest actor(Long userId, String email, String fullName, String role) {
        EventLiveActorRequest actor = new EventLiveActorRequest();
        actor.setUserId(userId);
        actor.setEmail(email);
        actor.setFullName(fullName);
        actor.setRole(role);
        return actor;
    }
}
