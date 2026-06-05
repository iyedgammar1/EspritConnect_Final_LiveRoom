package tn.esprit.espritconnect.opportunities.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.espritconnect.ai.ChatService;
import tn.esprit.espritconnect.auth.security.UserPrincipal;
import tn.esprit.espritconnect.opportunities.dto.request.ChatRequest;
import tn.esprit.espritconnect.opportunities.dto.response.ChatResponse;

/**
 * Chatbot career advisor (S-IA6).
 * Endpoint : POST /api/me/chat
 */
@RestController
@RequestMapping("/me/chat")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
public class ChatController {

    private final ChatService service;

    @PostMapping
    public ResponseEntity<ChatResponse> chat(
            @Valid @RequestBody ChatRequest req,
            @AuthenticationPrincipal UserPrincipal user) {
        return ResponseEntity.ok(service.reply(user.getId(), req));
    }
}
