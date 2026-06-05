package tn.esprit.espritconnect.opportunities.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import tn.esprit.espritconnect.ai.RecruiterAiService;
import tn.esprit.espritconnect.auth.security.UserPrincipal;
import tn.esprit.espritconnect.opportunities.entity.ApplicationNote;
import tn.esprit.espritconnect.opportunities.entity.Interview;
import tn.esprit.espritconnect.opportunities.entity.OfferTemplate;
import tn.esprit.espritconnect.opportunities.entity.TalentPoolEntry;
import tn.esprit.espritconnect.opportunities.entity.enums.ApplicationStatus;
import tn.esprit.espritconnect.opportunities.entity.enums.ContractType;
import tn.esprit.espritconnect.opportunities.entity.enums.OpportunityType;
import tn.esprit.espritconnect.opportunities.service.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Endpoints recruteur (Phase C - 15 features) :
 *  R-M1, R-M3, R-M4, R-M5, R-M6, R-M7, R-M8 + R-IA1 a R-IA8.
 */
@RestController
@RequestMapping("/recruiter")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('RECRUITER','ALUMNI','ADMIN')")
public class RecruiterController {

    private final RecruiterStatsService statsService;
    private final ApplicationNoteService noteService;
    private final TalentPoolService talentPool;
    private final OfferTemplateService templateService;
    private final BulkApplicationActionsService bulkService;
    private final InterviewService interviewService;
    private final RecruiterAiService ai;

    // ============ R-M1 : Dashboard global ============
    @GetMapping("/dashboard")
    public ResponseEntity<Map<String, Object>> dashboard(@AuthenticationPrincipal UserPrincipal u) {
        return ResponseEntity.ok(statsService.globalDashboard(u.getId()));
    }

    // ============ R-M8 : Stats par offre ============
    @GetMapping("/opportunities/{id}/stats")
    public ResponseEntity<Map<String, Object>> opportunityStats(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal u) {
        return ResponseEntity.ok(statsService.opportunityStats(id, u.getId()));
    }

    // ============ R-M3 : Application notes ============
    @PostMapping("/applications/{id}/notes")
    public ResponseEntity<Map<String, Object>> addNote(@PathVariable Long id,
                                                       @RequestBody Map<String, String> body,
                                                       @AuthenticationPrincipal UserPrincipal u) {
        ApplicationNote n = noteService.add(id, u.getId(), body.get("content"), body.get("tag"));
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
            "id", n.getId(), "content", n.getContent(), "tag", n.getTag() == null ? "" : n.getTag(),
            "createdAt", n.getCreatedAt()
        ));
    }
    @GetMapping("/applications/{id}/notes")
    public ResponseEntity<List<Map<String, Object>>> listNotes(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal u) {
        return ResponseEntity.ok(noteService.list(id, u.getId()));
    }
    @DeleteMapping("/notes/{noteId}")
    public ResponseEntity<Void> removeNote(@PathVariable Long noteId, @AuthenticationPrincipal UserPrincipal u) {
        noteService.remove(noteId, u.getId());
        return ResponseEntity.noContent().build();
    }

    // ============ R-M4 : Talent pool ============
    @GetMapping("/talent-pool")
    public ResponseEntity<List<Map<String, Object>>> talentPoolList(@AuthenticationPrincipal UserPrincipal u) {
        return ResponseEntity.ok(talentPool.list(u.getId()));
    }
    @PostMapping("/talent-pool/{candidateId}")
    public ResponseEntity<TalentPoolEntry> addToTalentPool(@PathVariable Long candidateId,
                                                           @RequestBody(required = false) Map<String, String> body,
                                                           @AuthenticationPrincipal UserPrincipal u) {
        String comment = body == null ? null : body.get("comment");
        String tags = body == null ? null : body.get("tags");
        return ResponseEntity.status(HttpStatus.CREATED).body(talentPool.add(u.getId(), candidateId, comment, tags));
    }
    @DeleteMapping("/talent-pool/{candidateId}")
    public ResponseEntity<Void> removeFromTalentPool(@PathVariable Long candidateId, @AuthenticationPrincipal UserPrincipal u) {
        talentPool.remove(u.getId(), candidateId);
        return ResponseEntity.noContent().build();
    }

    // ============ R-M5 : Offer templates ============
    @GetMapping("/templates")
    public ResponseEntity<List<Map<String, Object>>> listTemplates(@AuthenticationPrincipal UserPrincipal u) {
        return ResponseEntity.ok(templateService.list(u.getId()));
    }
    @PostMapping("/templates")
    public ResponseEntity<OfferTemplate> createTemplate(@RequestBody Map<String, Object> body, @AuthenticationPrincipal UserPrincipal u) {
        OpportunityType type = body.get("type") != null ? OpportunityType.valueOf(body.get("type").toString()) : null;
        ContractType contract = body.get("contractType") != null ? ContractType.valueOf(body.get("contractType").toString()) : null;
        OfferTemplate t = templateService.create(
            u.getId(),
            String.valueOf(body.get("name")),
            String.valueOf(body.getOrDefault("titleTemplate", "")),
            String.valueOf(body.getOrDefault("descriptionTemplate", "")),
            type, contract
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(t);
    }
    @DeleteMapping("/templates/{id}")
    public ResponseEntity<Void> deleteTemplate(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal u) {
        templateService.remove(id, u.getId());
        return ResponseEntity.noContent().build();
    }

    // ============ R-M6 : Bulk actions ============
    @PatchMapping("/applications/bulk-status")
    public ResponseEntity<Map<String, Object>> bulkStatus(@RequestBody Map<String, Object> body, @AuthenticationPrincipal UserPrincipal u) {
        @SuppressWarnings("unchecked")
        List<Integer> ids = (List<Integer>) body.get("applicationIds");
        ApplicationStatus status = ApplicationStatus.valueOf(body.get("status").toString());
        List<Long> longIds = ids.stream().map(Integer::longValue).toList();
        return ResponseEntity.ok(bulkService.bulkUpdateStatus(longIds, status, u.getId()));
    }

    // ============ R-M7 : Interview ============
    @PostMapping("/applications/{id}/interview")
    public ResponseEntity<Interview> proposeInterview(@PathVariable Long id,
                                                      @RequestBody Map<String, Object> body,
                                                      @AuthenticationPrincipal UserPrincipal u) {
        @SuppressWarnings("unchecked")
        List<String> slots = (List<String>) body.get("slots");
        List<LocalDateTime> parsed = slots.stream().map(LocalDateTime::parse).toList();
        Interview.Mode mode = body.get("mode") != null ? Interview.Mode.valueOf(body.get("mode").toString()) : Interview.Mode.ONLINE;
        String loc = (String) body.getOrDefault("locationOrLink", "");
        return ResponseEntity.status(HttpStatus.CREATED).body(interviewService.propose(id, parsed, mode, loc, u.getId()));
    }
    @GetMapping("/applications/{id}/interview")
    public ResponseEntity<Map<String, Object>> getInterview(@PathVariable Long id) {
        return ResponseEntity.ok(interviewService.getForApplication(id));
    }

    // ============ R-IA1 a R-IA8 ============
    @PostMapping("/ai/generate-offer-description")
    public ResponseEntity<Map<String, Object>> aiGenDescription(@RequestBody Map<String, Object> body) {
        @SuppressWarnings("unchecked")
        List<String> skills = (List<String>) body.getOrDefault("skills", List.of());
        return ResponseEntity.ok(ai.generateOfferDescription(
            String.valueOf(body.getOrDefault("title", "")),
            String.valueOf(body.getOrDefault("company", "")),
            skills,
            String.valueOf(body.getOrDefault("contractType", "")),
            String.valueOf(body.getOrDefault("location", ""))
        ));
    }
    @GetMapping("/ai/applications/{id}/rank")
    public ResponseEntity<Map<String, Object>> aiRank(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal u) {
        return ResponseEntity.ok(ai.rankApplication(id, u.getId()));
    }
    @GetMapping("/ai/applications/{id}/cv-summary")
    public ResponseEntity<Map<String, Object>> aiCvSummary(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal u) {
        return ResponseEntity.ok(ai.summarizeCv(id, u.getId()));
    }
    @GetMapping("/ai/applications/{id}/interview-questions")
    public ResponseEntity<Map<String, Object>> aiInterviewQuestions(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal u) {
        return ResponseEntity.ok(ai.suggestInterviewQuestions(id, u.getId()));
    }
    @GetMapping("/ai/applications/{id}/suspicious")
    public ResponseEntity<Map<String, Object>> aiSuspicious(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal u) {
        return ResponseEntity.ok(ai.detectSuspiciousApplication(id, u.getId()));
    }
    @PostMapping("/ai/salary-benchmark")
    public ResponseEntity<Map<String, Object>> aiSalaryBenchmark(@RequestBody Map<String, String> body) {
        return ResponseEntity.ok(ai.salaryBenchmark(
            body.getOrDefault("title", ""),
            body.getOrDefault("contractType", ""),
            body.getOrDefault("location", "")
        ));
    }
    @GetMapping("/ai/opportunities/{id}/duplicates")
    public ResponseEntity<Map<String, Object>> aiDuplicates(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal u) {
        return ResponseEntity.ok(ai.detectDuplicates(id, u.getId()));
    }
    @PostMapping("/ai/auto-tag-offer")
    public ResponseEntity<Map<String, Object>> aiAutoTag(@RequestBody Map<String, String> body) {
        return ResponseEntity.ok(ai.autoTagOffer(
            body.getOrDefault("title", ""),
            body.getOrDefault("description", "")
        ));
    }
}
