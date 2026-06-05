package tn.esprit.espritconnect.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import tn.esprit.espritconnect.auth.repository.UserRepository;
import tn.esprit.espritconnect.opportunities.entity.*;
import tn.esprit.espritconnect.opportunities.repository.*;

import java.util.*;

/**
 * Features IA Alumni (Phase D) :
 *  A-IA2 : Reco candidats a parrainer (suggere des etudiants en fonction d'une offre)
 *  A-IA4 : Insights reseau alumni (stats agregees sur les opportunites + temoignages)
 */
@Service @RequiredArgsConstructor
public class AlumniAiService {

    private static final Logger log = LoggerFactory.getLogger(AlumniAiService.class);
    private static final ObjectMapper M = new ObjectMapper();

    private final AiClient ai;
    private final OpportunityRepository opportunityRepo;
    private final ApplicationRepository applicationRepo;
    private final CompanyTestimonialRepository testimonialRepo;
    private final UserSkillRepository userSkillRepo;
    private final UserRepository userRepo;

    /**
     * A-IA2 : Reco candidats a parrainer pour une offre donnee.
     * Approche : pour chaque user (etudiant potentiel), calculer un score base sur l'overlap entre
     * ses skills et les skills requises par l'offre + experience. L'IA classe ensuite le top-K.
     */
    public Map<String, Object> recommendCandidatesToRefer(Long opportunityId, Long alumniId) {
        Opportunity opp = opportunityRepo.findById(opportunityId).orElseThrow();
        Set<String> requiredSkills = new HashSet<>();
        opp.getSkills().forEach(s -> requiredSkills.add(s.getSkill().getName().toLowerCase()));

        // candidats deja-postules a exclure
        Set<Long> alreadyApplied = new HashSet<>();
        applicationRepo.findByOpportunityId(opportunityId, org.springframework.data.domain.PageRequest.of(0, 200))
            .forEach(a -> alreadyApplied.add(a.getCandidate().getId()));

        // pour chaque user (limite a 50 pour rester rapide), calculer overlap
        List<Map<String, Object>> candidates = new ArrayList<>();
        userRepo.findAll().stream().limit(50).forEach(u -> {
            if (u.getId().equals(alumniId)) return;
            if (alreadyApplied.contains(u.getId())) return;
            List<UserSkill> userSkills = userSkillRepo.findByUserId(u.getId());
            if (userSkills.isEmpty()) return;
            long matches = userSkills.stream()
                .filter(us -> requiredSkills.contains(us.getSkill().getName().toLowerCase()))
                .count();
            if (matches == 0) return;
            int score = requiredSkills.isEmpty() ? 0 : (int) Math.round((100.0 * matches) / Math.max(1, requiredSkills.size()));
            List<String> matchedSkillNames = userSkills.stream()
                .filter(us -> requiredSkills.contains(us.getSkill().getName().toLowerCase()))
                .map(us -> us.getSkill().getName()).toList();
            Map<String, Object> c = new HashMap<>();
            c.put("userId", u.getId());
            c.put("name", u.getFullName() != null ? u.getFullName() : u.getEmail());
            c.put("matchedSkills", matchedSkillNames);
            c.put("score", score);
            candidates.add(c);
        });
        candidates.sort((a, b) -> Integer.compare((int) b.get("score"), (int) a.get("score")));
        List<Map<String, Object>> top = candidates.stream().limit(5).toList();

        // Demande a l'IA de generer une courte justification pour chaque candidat
        if (!top.isEmpty()) {
            String sys = "Tu es un alumni qui doit recommander des etudiants. Pour chaque candidat fourni, " +
                "redige une courte justification (1 phrase, francais) sur pourquoi le recommander pour l'offre. " +
                "Reponds en JSON : {\"reasons\":[{\"userId\":N,\"reason\":\"...\"},...]}";
            StringBuilder sb = new StringBuilder("Offre : ").append(opp.getTitle()).append("\n");
            sb.append("Skills requis : ").append(String.join(", ", requiredSkills)).append("\n\nCandidats :\n");
            for (Map<String, Object> c : top) {
                sb.append("- userId=").append(c.get("userId")).append(", name=").append(c.get("name"))
                    .append(", skills=").append(c.get("matchedSkills")).append("\n");
            }
            try {
                String json = ai.completeJson(sys, sb.toString());
                JsonNode root = M.readTree(json);
                Map<Long, String> reasonsMap = new HashMap<>();
                if (root.has("reasons")) {
                    for (JsonNode r : root.get("reasons")) {
                        if (r.has("userId") && r.has("reason"))
                            reasonsMap.put(r.get("userId").asLong(), r.get("reason").asText());
                    }
                }
                for (Map<String, Object> c : top) {
                    Object uid = c.get("userId");
                    Long lid = uid instanceof Long ? (Long) uid : Long.valueOf(uid.toString());
                    c.put("reason", reasonsMap.getOrDefault(lid, "Bon match sur les skills cles"));
                }
            } catch (Exception e) {
                log.debug("AI justifications failed, using fallback: {}", e.getMessage());
                for (Map<String, Object> c : top) c.put("reason", "Bon match sur les skills cles");
            }
        }

        return Map.of(
            "opportunityId", opportunityId,
            "candidates", top,
            "mockMode", ai.isMockMode()
        );
    }

    /**
     * A-IA4 : Insights reseau alumni.
     * Stats agregees + analyse IA (top sectors, salaires moyens, top entreprises).
     */
    public Map<String, Object> networkInsights() {
        List<Opportunity> all = opportunityRepo.findAll();
        Map<String, Long> bySector = new HashMap<>();
        Map<String, Long> byLocation = new HashMap<>();
        Map<String, Long> byType = new HashMap<>();
        double avgSalary = 0;
        long salariedCount = 0;
        double salarySum = 0;

        for (Opportunity o : all) {
            String sector = o.getCompany() != null ? safeStr(o.getCompany().getSector()) : "N/A";
            bySector.merge(sector, 1L, Long::sum);
            byLocation.merge(safeStr(o.getLocation()), 1L, Long::sum);
            byType.merge(o.getType() == null ? "N/A" : o.getType().name(), 1L, Long::sum);
            if (o.getSalary() != null) {
                salarySum += o.getSalary().doubleValue();
                salariedCount++;
            }
        }
        if (salariedCount > 0) avgSalary = Math.round((salarySum / salariedCount) * 100.0) / 100.0;

        // Top 3 secteurs
        List<Map<String, Object>> topSectors = bySector.entrySet().stream()
            .sorted(Map.Entry.<String, Long>comparingByValue().reversed()).limit(3)
            .map(e -> { Map<String, Object> m = new HashMap<>(); m.put("name", e.getKey()); m.put("count", e.getValue()); return m; }).toList();
        List<Map<String, Object>> topLocations = byLocation.entrySet().stream()
            .sorted(Map.Entry.<String, Long>comparingByValue().reversed()).limit(3)
            .map(e -> { Map<String, Object> m = new HashMap<>(); m.put("name", e.getKey()); m.put("count", e.getValue()); return m; }).toList();

        // Top entreprises notees
        Map<Long, double[]> companyRatings = new HashMap<>(); // {companyId : [sumRating, count]}
        Map<Long, String> companyNames = new HashMap<>();
        for (CompanyTestimonial t : testimonialRepo.findAll()) {
            Long cid = t.getCompany().getId();
            companyRatings.computeIfAbsent(cid, k -> new double[]{0, 0});
            companyRatings.get(cid)[0] += t.getRating();
            companyRatings.get(cid)[1] += 1;
            companyNames.put(cid, t.getCompany().getName());
        }
        List<Map<String, Object>> topRatedCompanies = companyRatings.entrySet().stream()
            .map(e -> {
                double avg = e.getValue()[0] / e.getValue()[1];
                Map<String, Object> m = new HashMap<>();
                m.put("companyId", e.getKey());
                m.put("name", companyNames.get(e.getKey()));
                m.put("averageRating", Math.round(avg * 10) / 10.0);
                m.put("reviewCount", (long) e.getValue()[1]);
                return m;
            })
            .sorted((a, b) -> Double.compare((Double) b.get("averageRating"), (Double) a.get("averageRating")))
            .limit(5).toList();

        // Resume IA
        String sys = "Tu es un analyste de donnees alumni. Redige 2-3 phrases en FRANCAIS qui resument les insights " +
            "(secteurs porteurs, localisations, niveau salaire). Pas de markdown, ton direct.";
        StringBuilder ctx = new StringBuilder();
        ctx.append("Total offres : ").append(all.size()).append("\n");
        ctx.append("Salaire moyen : ").append(avgSalary).append(" TND\n");
        ctx.append("Top secteurs : ").append(topSectors).append("\n");
        ctx.append("Top villes : ").append(topLocations).append("\n");
        String summary;
        try { summary = ai.complete(sys, ctx.toString()); }
        catch (Exception e) { summary = "Le reseau alumni concentre ses opportunites dans " +
            (topSectors.isEmpty() ? "differents secteurs" : topSectors.get(0).get("name")) + "."; }

        return Map.of(
            "totalOpportunities", all.size(),
            "averageSalary", avgSalary,
            "topSectors", topSectors,
            "topLocations", topLocations,
            "byType", byType,
            "topRatedCompanies", topRatedCompanies,
            "aiSummary", summary,
            "mockMode", ai.isMockMode()
        );
    }

    private String safeStr(String s) { return s == null || s.isBlank() ? "N/A" : s; }
}
