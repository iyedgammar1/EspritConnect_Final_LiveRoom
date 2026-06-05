package tn.esprit.gestionfoyer.Controllers;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import tn.esprit.gestionfoyer.Entities.EventNotification;
import tn.esprit.gestionfoyer.Services.EventNotificationService;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/event-notifications")
public class EventNotificationController {

    private final EventNotificationService notificationService;

    @GetMapping
    public List<EventNotification> getNotifications(
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String email
    ) {
        return notificationService.findForRecipient(userId, email);
    }

    @GetMapping("/unread-count")
    public Map<String, Long> getUnreadCount(
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String email
    ) {
        return Map.of("count", notificationService.countUnreadForRecipient(userId, email));
    }

    @PostMapping("/mark-read")
    public void markRead(
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String email
    ) {
        notificationService.markReadForRecipient(userId, email);
    }

    @PostMapping("/{id}/mark-read")
    public void markReadById(@PathVariable Long id) {
        notificationService.markReadById(id);
    }

    @DeleteMapping("/{id}")
    public void deleteNotification(@PathVariable Long id) {
        notificationService.deleteById(id);
    }

    @DeleteMapping
    public void deleteNotifications(
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String email
    ) {
        notificationService.deleteForRecipient(userId, email);
    }
}
