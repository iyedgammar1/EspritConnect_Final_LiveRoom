package tn.esprit.espritconnect.opportunities.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import tn.esprit.espritconnect.auth.security.UserPrincipal;
import tn.esprit.espritconnect.opportunities.dto.response.BookmarkDTO;
import tn.esprit.espritconnect.opportunities.service.BookmarkService;

@RestController
@RequestMapping("/me/bookmarks")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
public class BookmarkController {

    private final BookmarkService service;

    @PostMapping("/{opportunityId}")
    public ResponseEntity<BookmarkDTO> add(
            @PathVariable Long opportunityId,
            @AuthenticationPrincipal UserPrincipal user) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(service.add(opportunityId, user.getId()));
    }

    @DeleteMapping("/{opportunityId}")
    public ResponseEntity<Void> remove(
            @PathVariable Long opportunityId,
            @AuthenticationPrincipal UserPrincipal user) {
        service.remove(opportunityId, user.getId());
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    public ResponseEntity<Page<BookmarkDTO>> getMyBookmarks(
            @AuthenticationPrincipal UserPrincipal user,
            Pageable pageable) {
        return ResponseEntity.ok(service.getMyBookmarks(user.getId(), pageable));
    }
}
