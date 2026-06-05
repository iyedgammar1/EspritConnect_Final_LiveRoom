package tn.esprit.espritconnect.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import tn.esprit.espritconnect.opportunities.dto.response.GapAnalysisDTO;
import tn.esprit.espritconnect.opportunities.dto.response.MatchScoreDTO;
import tn.esprit.espritconnect.opportunities.entity.Application;
import tn.esprit.espritconnect.opportunities.entity.Bookmark;
import tn.esprit.espritconnect.opportunities.repository.ApplicationRepository;
import tn.esprit.espritconnect.opportunities.repository.BookmarkRepository;
import tn.esprit.espritconnect.opportunities.repository.OpportunitySkillRepository;

import java.util.*;
import java.util.stream.Collectors;

/**
 * S-IA5 : analyse les skills manquantes du user a travers ses bookmarks + candidatures,
 * puis demande a l'IA des recommandations d'apprentissage pour les top skills.
 */
@Service
@RequiredArgsConstructor
public class SkillsGapService {

    private static final Logger log = LoggerFactory.getLogger(SkillsGapService.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final int TOP_GAPS = 6;

    private static final String SYSTEM_PROMPT = """
        Tu es un coach carriere pour des etudiants ESPRIT (ecole d'ingenieurs Tunisie).
        Tu recois une liste de skills (technologies/competences) qu'un etudiant doit acquerir
        pour matcher les offres qu'il vise.

        Ta mission : pour chaque skill, fournir un mini-plan d'apprentissage concret.

        Schema JSON STRICT a retourner :
        {
          "summary": "<phrase synthese 1-2 phrases en francais>",
          "items": [
            {
              "skill": "<nom skill>",
              "category": "<language|framework|tool|soft|domain>",
              "recommendations": ["resource 1", "resource 2", "resource 3"],
              "estimatedLearningTime": "<ex: 2 semaines, 1 mois, 3 mois>"
            }
          ]
        }

        Regles :
        - Les recommendations doivent etre concretes : nom de cours/tutoriel (ex: "Spring Boot par Baeldung"),
          projet a realiser ("Construire une API REST CRUD"), ou ressource (livre, video, doc officielle).
        - Maximum 3 recommendations par skill.
        - estimatedLearningTime realiste (pas plus de 3 mois pour atteindre un niveau intermediaire).
        - Reponds UNIQUEMENT en JSON valide, sans markdown.
        """;

    private final ApplicationRepository applicationRepo;
    private final BookmarkRepository bookmarkRepo;
    private final OpportunitySkillRepository opportunitySkillRepo;
    private final MatchScoreService matchScoreService;
    private final AiClient ai;

    public GapAnalysisDTO analyze(Long userId) {
        // 1. Collecter les opportunityIds : bookmarks + candidatures
        Set<Long> opportunityIds = new LinkedHashSet<>();
        org.springframework.data.domain.Pageable all = org.springframework.data.domain.Pageable.unpaged();
        bookmarkRepo.findByUserId(userId, all).getContent()
            .forEach((Bookmark b) -> opportunityIds.add(b.getOpportunity().getId()));
        applicationRepo.findByCandidateId(userId, all).getContent()
            .forEach((Application a) -> opportunityIds.add(a.getOpportunity().getId()));

        if (opportunityIds.isEmpty()) {
            return GapAnalysisDTO.builder()
                .opportunitiesAnalyzed(0)
                .summary("Tu n'as encore ni postule ni bookmarke d'offre. Explore les offres et marque celles qui t'interessent : on analysera ensuite quelles competences acquerir en priorite.")
                .topGaps(List.of())
                .mockMode(ai.isMockMode())
                .build();
        }

        // 2. Aggreger les missingSkills via les match scores deja calcules (cache MatchScoreService)
        Map<String, SkillStat> gapsByName = new HashMap<>();
        for (Long oppId : opportunityIds) {
            MatchScoreDTO match = matchScoreService.compute(oppId, userId);
            for (String missing : match.getMissingSkills()) {
                String key = missing.toLowerCase(Locale.ROOT).trim();
                if (key.isEmpty()) continue;
                gapsByName.computeIfAbsent(key, k -> new SkillStat(k, null)).frequency++;
            }
        }

        // Enrichir avec category trouvee via OpportunitySkillRepository (best-effort)
        gapsByName.values().forEach(stat -> {
            opportunityIds.stream()
                .flatMap(id -> opportunitySkillRepo.findByOpportunityId(id).stream())
                .filter(os -> os.getSkill().getName().equalsIgnoreCase(stat.name))
                .findFirst()
                .ifPresent(os -> stat.category = os.getSkill().getCategory());
        });

        // 3. Top TOP_GAPS skills par frequence
        List<SkillStat> top = gapsByName.values().stream()
            .sorted(Comparator.<SkillStat>comparingInt(s -> -s.frequency))
            .limit(TOP_GAPS)
            .toList();

        if (top.isEmpty()) {
            return GapAnalysisDTO.builder()
                .opportunitiesAnalyzed(opportunityIds.size())
                .summary("Tu as deja les competences cles pour les offres que tu vises - excellent profil !")
                .topGaps(List.of())
                .mockMode(ai.isMockMode())
                .build();
        }

        // 4. Demander a l'IA les recommandations d'apprentissage
        String prompt = buildPrompt(top, opportunityIds.size());
        String json = ai.completeJson(SYSTEM_PROMPT, prompt);
        GapAnalysisDTO result = parseAi(json, top);
        result.setOpportunitiesAnalyzed(opportunityIds.size());
        result.setMockMode(ai.isMockMode());

        // 5. Calculer percentage et fusionner avec recommendations IA
        int total = opportunityIds.size();
        for (GapAnalysisDTO.GapItem item : result.getTopGaps()) {
            SkillStat stat = gapsByName.get(item.getSkill().toLowerCase(Locale.ROOT));
            if (stat != null) {
                item.setFrequency(stat.frequency);
                item.setPercentage((int) Math.round(100.0 * stat.frequency / total));
                if (item.getCategory() == null) item.setCategory(stat.category);
            }
        }

        return result;
    }

    private String buildPrompt(List<SkillStat> top, int totalOpps) {
        StringBuilder sb = new StringBuilder();
        sb.append("Etudiant ESPRIT - analyse ses ").append(totalOpps).append(" offres ciblees.\n\n");
        sb.append("Skills manquantes (avec frequence d'apparition dans les offres) :\n");
        for (SkillStat s : top) {
            sb.append("  - ").append(s.name);
            if (s.category != null) sb.append(" (").append(s.category).append(")");
            sb.append(" : presente dans ").append(s.frequency).append("/").append(totalOpps).append(" offres\n");
        }
        sb.append("\nFournis un plan d'apprentissage concret pour chacune.");
        return sb.toString();
    }

    private GapAnalysisDTO parseAi(String json, List<SkillStat> fallbackTop) {
        try {
            JsonNode root = MAPPER.readTree(json);
            String summary = root.path("summary").asText("");
            JsonNode items = root.path("items");
            List<GapAnalysisDTO.GapItem> gaps = new ArrayList<>();
            if (items.isArray()) {
                for (JsonNode it : items) {
                    String skill = it.path("skill").asText("").trim().toLowerCase(Locale.ROOT);
                    if (skill.isEmpty()) continue;
                    List<String> recs = new ArrayList<>();
                    it.path("recommendations").forEach(r -> { if (!r.asText().isBlank()) recs.add(r.asText()); });
                    gaps.add(GapAnalysisDTO.GapItem.builder()
                        .skill(skill)
                        .category(emptyToNull(it.path("category").asText("")))
                        .recommendations(recs)
                        .estimatedLearningTime(emptyToNull(it.path("estimatedLearningTime").asText("")))
                        .build());
                }
            }
            if (gaps.isEmpty()) gaps = heuristicFallback(fallbackTop);
            if (summary.isBlank()) summary = "Voici tes priorites d'apprentissage pour matcher tes offres ciblees.";
            return GapAnalysisDTO.builder().summary(summary).topGaps(gaps).build();
        } catch (Exception e) {
            log.error("Gap analysis IA parse error : {}", json, e);
            return GapAnalysisDTO.builder()
                .summary("Voici tes priorites d'apprentissage (recommandations heuristiques).")
                .topGaps(heuristicFallback(fallbackTop))
                .build();
        }
    }

    private List<GapAnalysisDTO.GapItem> heuristicFallback(List<SkillStat> top) {
        return top.stream().map(s -> GapAnalysisDTO.GapItem.builder()
            .skill(s.name)
            .category(s.category)
            .recommendations(List.of(
                "Suis le tutoriel officiel " + s.name,
                "Construis un mini-projet pratique avec " + s.name,
                "Cherche un cours Udemy/Coursera sur " + s.name
            ))
            .estimatedLearningTime("2-4 semaines")
            .build()
        ).collect(Collectors.toList());
    }

    private static String emptyToNull(String s) {
        return (s == null || s.isBlank()) ? null : s;
    }

    /** Structure interne pour aggregation. */
    private static class SkillStat {
        String name;
        String category;
        int frequency = 0;
        SkillStat(String name, String category) { this.name = name; this.category = category; }
    }
}
