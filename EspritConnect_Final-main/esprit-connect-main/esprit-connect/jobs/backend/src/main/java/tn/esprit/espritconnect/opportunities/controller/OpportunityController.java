package tn.esprit.espritconnect.opportunities.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import tn.esprit.espritconnect.auth.security.UserPrincipal;
import tn.esprit.espritconnect.opportunities.dto.request.OpportunityCreateDTO;
import tn.esprit.espritconnect.opportunities.dto.request.OpportunitySearchDTO;
import tn.esprit.espritconnect.opportunities.dto.request.OpportunityUpdateDTO;
import tn.esprit.espritconnect.opportunities.dto.response.MatchScoreDTO;
import tn.esprit.espritconnect.opportunities.dto.response.OpportunityDetailDTO;
import tn.esprit.espritconnect.opportunities.dto.response.OpportunityListDTO;
import tn.esprit.espritconnect.opportunities.service.OpportunityService;
import tn.esprit.espritconnect.ai.MatchScoreService;
import tn.esprit.espritconnect.ai.CoverLetterService;

@RestController
@RequestMapping("/opportunities")
@RequiredArgsConstructor
public class OpportunityController {

    private final OpportunityService service;
    private final MatchScoreService matchScoreService;
    private final CoverLetterService coverLetterService;

    @PostMapping
    @PreAuthorize("hasAnyRole('RECRUITER','ALUMNI','ADMIN')")
    public ResponseEntity<OpportunityDetailDTO> create(
            @Valid @RequestBody OpportunityCreateDTO dto,
            @AuthenticationPrincipal UserPrincipal user) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(service.create(dto, user.getId()));
    }

    @GetMapping("/public/recent")
    public ResponseEntity<java.util.List<OpportunityListDTO>> listRecentPublic(
            @org.springframework.web.bind.annotation.RequestParam(defaultValue = "3") int size) {
        return ResponseEntity.ok(service.listRecent(size));
    }

    @GetMapping
    public ResponseEntity<Page<OpportunityListDTO>> list(Pageable pageable) {
        return ResponseEntity.ok(service.list(pageable));
    }

    @PostMapping("/search")
    public ResponseEntity<Page<OpportunityListDTO>> search(
            @RequestBody OpportunitySearchDTO criteria,
            Pageable pageable) {
        return ResponseEntity.ok(service.search(criteria, pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<OpportunityDetailDTO> getOne(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal user) {
        Long userId = user != null ? user.getId() : null;
        return ResponseEntity.ok(service.getById(id, userId));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('RECRUITER','ALUMNI','ADMIN')")
    public ResponseEntity<OpportunityDetailDTO> update(
            @PathVariable Long id,
            @Valid @RequestBody OpportunityUpdateDTO dto,
            @AuthenticationPrincipal UserPrincipal user) {
        return ResponseEntity.ok(service.update(id, dto, user.getId()));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('RECRUITER','ALUMNI','ADMIN')")
    public ResponseEntity<Void> delete(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal user) {
        service.delete(id, user.getId());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me/posted")
    @PreAuthorize("hasAnyRole('RECRUITER','ALUMNI','ADMIN')")
    public ResponseEntity<Page<OpportunityListDTO>> myOpportunities(
            @AuthenticationPrincipal UserPrincipal user,
            Pageable pageable) {
        return ResponseEntity.ok(service.getMyOpportunities(user.getId(), pageable));
    }

    /**
     * S-IA2 : calcule le score de match (0-100) entre l'utilisateur connecte et cette offre.
     * Cache memoire 30 min cote serveur.
     */
    @GetMapping("/{id}/match")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<MatchScoreDTO> matchScore(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal user) {
        return ResponseEntity.ok(matchScoreService.compute(id, user.getId()));
    }

    /**
     * S-IA4 : genere une lettre de motivation par IA pour l'utilisateur connecte
     * sur l'offre cible. Utilise par ApplyFormComponent (bouton "Generer ma lettre").
     */
    @PostMapping("/{id}/generate-cover-letter")
    @PreAuthorize("hasAnyRole('STUDENT','ALUMNI')")
    public ResponseEntity<CoverLetterService.CoverLetterResult> generateCoverLetter(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal user) {
        return ResponseEntity.ok(coverLetterService.generate(id, user.getId()));
    }
}
