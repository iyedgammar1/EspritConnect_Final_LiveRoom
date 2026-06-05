package tn.esprit.espritconnect.opportunities.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.espritconnect.auth.entity.User;
import tn.esprit.espritconnect.auth.repository.UserRepository;
import tn.esprit.espritconnect.opportunities.entity.*;
import tn.esprit.espritconnect.opportunities.repository.*;

import java.util.*;

/**
 * Services agreges pour les features ALUMNI (Phase D) :
 *  A-M3 referencer un etudiant
 *  A-M6 temoignage entreprise
 *  A-M4 utilise un simple flag sur Opportunity (gere via OpportunityService)
 */
@Service @RequiredArgsConstructor
@Transactional
public class AlumniService {

    private final ReferralRepository referralRepo;
    private final CompanyTestimonialRepository testimonialRepo;
    private final OpportunityRepository opportunityRepo;
    private final CompanyRepository companyRepo;
    private final UserRepository userRepo;

    /* ============ A-M3 Referrals ============ */
    public Referral createReferral(Long alumniId, Long studentId, Long opportunityId, String message) {
        if (referralRepo.existsByAlumniIdAndStudentIdAndOpportunityId(alumniId, studentId, opportunityId)) {
            throw new IllegalStateException("Cet etudiant est deja recommande pour cette offre");
        }
        User alumni = userRepo.findById(alumniId).orElseThrow();
        User student = userRepo.findById(studentId).orElseThrow();
        Opportunity opp = opportunityRepo.findById(opportunityId).orElseThrow();
        Referral r = Referral.builder()
            .alumni(alumni).student(student).opportunity(opp).message(message).build();
        return referralRepo.save(r);
    }
    public List<Map<String, Object>> listByAlumni(Long alumniId) {
        return referralRepo.findByAlumniId(alumniId).stream().map(this::referralToMap).toList();
    }
    public List<Map<String, Object>> listForStudent(Long studentId) {
        return referralRepo.findByStudentId(studentId).stream().map(this::referralToMap).toList();
    }
    public void deleteReferral(Long referralId, Long alumniId) {
        Referral r = referralRepo.findById(referralId).orElseThrow();
        if (!r.getAlumni().getId().equals(alumniId)) throw new IllegalStateException("Pas ton referral");
        referralRepo.delete(r);
    }
    private Map<String, Object> referralToMap(Referral r) {
        Map<String, Object> m = new HashMap<>();
        m.put("id", r.getId());
        m.put("studentId", r.getStudent().getId());
        m.put("studentName", safeName(r.getStudent()));
        m.put("opportunityId", r.getOpportunity().getId());
        m.put("opportunityTitle", r.getOpportunity().getTitle());
        m.put("alumniName", safeName(r.getAlumni()));
        m.put("message", r.getMessage());
        m.put("createdAt", r.getCreatedAt());
        return m;
    }

    /* ============ A-M6 Testimonials ============ */
    public CompanyTestimonial createTestimonial(Long alumniId, Long companyId, Integer rating,
                                                String position, Integer yearsWorked, String pros, String cons, String content) {
        if (testimonialRepo.existsByAlumniIdAndCompanyId(alumniId, companyId)) {
            throw new IllegalStateException("Tu as deja temoigne sur cette entreprise");
        }
        if (rating == null || rating < 1 || rating > 5) throw new IllegalArgumentException("Note 1..5 requise");
        User alumni = userRepo.findById(alumniId).orElseThrow();
        Company c = companyRepo.findById(companyId).orElseThrow();
        CompanyTestimonial t = CompanyTestimonial.builder()
            .alumni(alumni).company(c).rating(rating)
            .position(position).yearsWorked(yearsWorked)
            .pros(pros).cons(cons).content(content).build();
        return testimonialRepo.save(t);
    }
    public List<Map<String, Object>> listTestimonialsForCompany(Long companyId) {
        return testimonialRepo.findByCompanyId(companyId).stream().map(this::testimonialToMap).toList();
    }
    public Map<String, Object> testimonialStatsForCompany(Long companyId) {
        List<CompanyTestimonial> all = testimonialRepo.findByCompanyId(companyId);
        if (all.isEmpty()) return Map.of("count", 0, "averageRating", 0);
        double avg = all.stream().mapToInt(CompanyTestimonial::getRating).average().orElse(0);
        return Map.of("count", all.size(), "averageRating", Math.round(avg * 10) / 10.0);
    }
    private Map<String, Object> testimonialToMap(CompanyTestimonial t) {
        Map<String, Object> m = new HashMap<>();
        m.put("id", t.getId());
        m.put("rating", t.getRating());
        m.put("position", t.getPosition());
        m.put("yearsWorked", t.getYearsWorked());
        m.put("pros", t.getPros());
        m.put("cons", t.getCons());
        m.put("content", t.getContent());
        m.put("alumniName", safeName(t.getAlumni()));
        m.put("companyName", t.getCompany().getName());
        m.put("createdAt", t.getCreatedAt());
        return m;
    }

    /* ============ Helpers ============ */
    private String safeName(User u) {
        return u.getFullName() != null && !u.getFullName().isBlank() ? u.getFullName() : u.getEmail();
    }
}
