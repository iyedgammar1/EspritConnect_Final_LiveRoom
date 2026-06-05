package tn.esprit.espritconnect.opportunities.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import tn.esprit.espritconnect.ai.CvSkillsExtractor;
import tn.esprit.espritconnect.ai.SkillsGapService;
import tn.esprit.espritconnect.auth.security.UserPrincipal;
import tn.esprit.espritconnect.opportunities.dto.request.UserSkillRequest;
import tn.esprit.espritconnect.opportunities.dto.response.GapAnalysisDTO;
import tn.esprit.espritconnect.opportunities.dto.response.UserSkillDTO;
import tn.esprit.espritconnect.opportunities.service.UserSkillService;

import java.util.List;

/**
 * Endpoints CRUD des skills de l'utilisateur connecte.
 * Tous les roles peuvent gerer leur profil skills (etudiants, alumni, recruteurs).
 *
 *  GET    /api/me/skills                  -> liste mes skills
 *  POST   /api/me/skills                  -> ajouter une skill
 *  PUT    /api/me/skills/{userSkillId}    -> update level/years
 *  DELETE /api/me/skills/{userSkillId}    -> retirer
 */
@RestController
@RequestMapping("/me/skills")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
public class UserSkillController {

    private final UserSkillService service;
    private final CvSkillsExtractor cvExtractor;
    private final SkillsGapService gapService;

    @GetMapping
    public ResponseEntity<List<UserSkillDTO>> mySkills(@AuthenticationPrincipal UserPrincipal user) {
        return ResponseEntity.ok(service.listForUser(user.getId()));
    }

    @PostMapping
    public ResponseEntity<UserSkillDTO> addSkill(
            @Valid @RequestBody UserSkillRequest req,
            @AuthenticationPrincipal UserPrincipal user) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(service.add(user.getId(), req, false));
    }

    @PutMapping("/{userSkillId}")
    public ResponseEntity<UserSkillDTO> updateSkill(
            @PathVariable Long userSkillId,
            @Valid @RequestBody UserSkillRequest req,
            @AuthenticationPrincipal UserPrincipal user) {
        return ResponseEntity.ok(service.update(user.getId(), userSkillId, req));
    }

    @DeleteMapping("/{userSkillId}")
    public ResponseEntity<Void> removeSkill(
            @PathVariable Long userSkillId,
            @AuthenticationPrincipal UserPrincipal user) {
        service.remove(user.getId(), userSkillId);
        return ResponseEntity.noContent().build();
    }

    /**
     * S-IA1 : extrait automatiquement les skills d'un CV PDF via OpenAI
     * et les ajoute au profil de l'utilisateur (flag fromCvExtraction=true).
     */
    @PostMapping(value = "/extract-from-cv", consumes = "multipart/form-data")
    public ResponseEntity<CvSkillsExtractor.ExtractionResult> extractFromCv(
            @RequestParam("cv") MultipartFile cv,
            @AuthenticationPrincipal UserPrincipal user) {
        if (cv.isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        if (!"application/pdf".equals(cv.getContentType())) {
            return ResponseEntity.badRequest().build();
        }
        if (cv.getSize() > 5L * 1024 * 1024) {
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.ok(cvExtractor.extractFromCv(cv, user.getId()));
    }

    /**
     * S-IA5 : analyse les skills manquantes du user sur ses bookmarks + candidatures,
     * et renvoie un plan d'apprentissage genere par IA pour les top skills.
     * URL : GET /api/me/skills/gap
     */
    @GetMapping("/gap")
    public ResponseEntity<GapAnalysisDTO> skillsGap(@AuthenticationPrincipal UserPrincipal user) {
        return ResponseEntity.ok(gapService.analyze(user.getId()));
    }
}
