package tn.esprit.espritconnect.opportunities.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.espritconnect.opportunities.entity.Application;
import tn.esprit.espritconnect.opportunities.entity.Interview;
import tn.esprit.espritconnect.opportunities.repository.ApplicationRepository;
import tn.esprit.espritconnect.opportunities.repository.InterviewRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** R-M7 : planification d'entretien. */
@Service @RequiredArgsConstructor @Transactional
public class InterviewService {

    private final InterviewRepository interviewRepo;
    private final ApplicationRepository appRepo;

    public Interview propose(Long applicationId, List<LocalDateTime> slots,
                             Interview.Mode mode, String locationOrLink, Long recruiterId) {
        Application app = appRepo.findById(applicationId).orElseThrow();
        if (!app.getOpportunity().getPostedBy().getId().equals(recruiterId)) {
            throw new IllegalStateException("Pas ton offre");
        }
        String slotsCsv = slots.stream().map(LocalDateTime::toString).collect(Collectors.joining(";"));

        Interview existing = interviewRepo.findByApplicationId(applicationId).orElse(null);
        if (existing != null) {
            existing.setProposedSlots(slotsCsv);
            existing.setMode(mode);
            existing.setLocationOrLink(locationOrLink);
            existing.setStatus(Interview.Status.PROPOSED);
            return interviewRepo.save(existing);
        }
        return interviewRepo.save(Interview.builder()
            .application(app)
            .proposedSlots(slotsCsv)
            .mode(mode)
            .locationOrLink(locationOrLink)
            .status(Interview.Status.PROPOSED)
            .build());
    }

    public Interview confirm(Long interviewId, LocalDateTime chosenSlot, Long candidateId) {
        Interview iv = interviewRepo.findById(interviewId).orElseThrow();
        if (!iv.getApplication().getCandidate().getId().equals(candidateId)) {
            throw new IllegalStateException("Tu n'es pas le candidat de cet entretien");
        }
        iv.setConfirmedSlot(chosenSlot);
        iv.setStatus(Interview.Status.CONFIRMED);
        return interviewRepo.save(iv);
    }

    public void cancel(Long interviewId, Long userId) {
        Interview iv = interviewRepo.findById(interviewId).orElseThrow();
        boolean isRecruiter = iv.getApplication().getOpportunity().getPostedBy().getId().equals(userId);
        boolean isCandidate = iv.getApplication().getCandidate().getId().equals(userId);
        if (!isRecruiter && !isCandidate) throw new IllegalStateException("Non autorise");
        iv.setStatus(Interview.Status.CANCELLED);
        interviewRepo.save(iv);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getForApplication(Long applicationId) {
        Interview iv = interviewRepo.findByApplicationId(applicationId).orElse(null);
        if (iv == null) return Map.of("exists", false);
        java.util.Map<String, Object> m = new java.util.LinkedHashMap<>();
        m.put("exists", true);
        m.put("id", iv.getId());
        m.put("proposedSlots", iv.getProposedSlots() == null ? List.of() :
            List.of(iv.getProposedSlots().split(";")));
        m.put("confirmedSlot", iv.getConfirmedSlot());
        m.put("status", iv.getStatus().name());
        m.put("mode", iv.getMode().name());
        m.put("locationOrLink", iv.getLocationOrLink());
        return m;
    }
}
