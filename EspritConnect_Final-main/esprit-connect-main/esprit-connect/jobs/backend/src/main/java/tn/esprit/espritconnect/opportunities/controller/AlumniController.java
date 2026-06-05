package tn.esprit.espritconnect.opportunities.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import tn.esprit.espritconnect.ai.AlumniAiService;
import tn.esprit.espritconnect.auth.security.UserPrincipal;
import tn.esprit.espritconnect.opportunities.entity.CompanyTestimonial;
import tn.esprit.espritconnect.opportunities.entity.Referral;
import tn.esprit.espritconnect.opportunities.service.AlumniService;

import java.util.List;
import java.util.Map;

/**
 * Endpoints alumni (Phase D).
 *  A-M3 referrals, A-M6 testimonials, A-IA2 reco candidats, A-IA4 insights reseau.
 *  A-M4 (offres alumni-only) gere via Opportunity.alumniOnly flag deja existant.
 */
@RestController
@RequestMapping("/alumni")
@RequiredArgsConstructor
public class AlumniController {

    private final AlumniService alumniService;
    private final AlumniAiService aiService;

    /* ============ A-M3 Referrals ============ */
    @PostMapping("/referrals")
    @PreAuthorize("hasAnyRole('ALUMNI','ADMIN')")
    public ResponseEntity<Map<String, Object>> createReferral(@RequestBody Map<String, Object> body,
                                                              @AuthenticationPrincipal UserPrincipal u) {
        Long studentId = Long.valueOf(body.get("studentId").toString());
        Long oppId = Long.valueOf(body.get("opportunityId").toString());
        String message = (String) body.getOrDefault("message", "");
        Referral r = alumniService.createReferral(u.getId(), studentId, oppId, message);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
            "id", r.getId(), "studentId", studentId, "opportunityId", oppId,
            "message", r.getMessage() == null ? "" : r.getMessage(),
            "createdAt", r.getCreatedAt()
        ));
    }
    @GetMapping("/referrals/my")
    @PreAuthorize("hasAnyRole('ALUMNI','ADMIN')")
    public ResponseEntity<List<Map<String, Object>>> myReferrals(@AuthenticationPrincipal UserPrincipal u) {
        return ResponseEntity.ok(alumniService.listByAlumni(u.getId()));
    }
    @GetMapping("/referrals/for-me")
    public ResponseEntity<List<Map<String, Object>>> referralsForMe(@AuthenticationPrincipal UserPrincipal u) {
        return ResponseEntity.ok(alumniService.listForStudent(u.getId()));
    }
    @DeleteMapping("/referrals/{id}")
    @PreAuthorize("hasAnyRole('ALUMNI','ADMIN')")
    public ResponseEntity<Void> deleteReferral(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal u) {
        alumniService.deleteReferral(id, u.getId());
        return ResponseEntity.noContent().build();
    }

    /* ============ A-M6 Testimonials ============ */
    @PostMapping("/testimonials")
    @PreAuthorize("hasAnyRole('ALUMNI','ADMIN')")
    public ResponseEntity<CompanyTestimonial> createTestimonial(@RequestBody Map<String, Object> body,
                                                                @AuthenticationPrincipal UserPrincipal u) {
        Long companyId = Long.valueOf(body.get("companyId").toString());
        Integer rating = ((Number) body.get("rating")).intValue();
        Integer years = body.get("yearsWorked") == null ? null : ((Number) body.get("yearsWorked")).intValue();
        return ResponseEntity.status(HttpStatus.CREATED).body(alumniService.createTestimonial(
            u.getId(), companyId, rating,
            (String) body.getOrDefault("position", ""),
            years,
            (String) body.getOrDefault("pros", ""),
            (String) body.getOrDefault("cons", ""),
            (String) body.getOrDefault("content", "")
        ));
    }
    @GetMapping("/testimonials/company/{companyId}")
    public ResponseEntity<List<Map<String, Object>>> testimonialsForCompany(@PathVariable Long companyId) {
        return ResponseEntity.ok(alumniService.listTestimonialsForCompany(companyId));
    }
    @GetMapping("/testimonials/company/{companyId}/stats")
    public ResponseEntity<Map<String, Object>> testimonialStats(@PathVariable Long companyId) {
        return ResponseEntity.ok(alumniService.testimonialStatsForCompany(companyId));
    }

    /* ============ A-IA2 Reco candidats a parrainer ============ */
    @GetMapping("/ai/opportunities/{id}/refer-candidates")
    @PreAuthorize("hasAnyRole('ALUMNI','ADMIN')")
    public ResponseEntity<Map<String, Object>> aiReferCandidates(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal u) {
        return ResponseEntity.ok(aiService.recommendCandidatesToRefer(id, u.getId()));
    }

    /* ============ A-IA4 Insights reseau alumni ============ */
    @GetMapping("/ai/network-insights")
    @PreAuthorize("hasAnyRole('ALUMNI','ADMIN')")
    public ResponseEntity<Map<String, Object>> aiNetworkInsights() {
        return ResponseEntity.ok(aiService.networkInsights());
    }
}
