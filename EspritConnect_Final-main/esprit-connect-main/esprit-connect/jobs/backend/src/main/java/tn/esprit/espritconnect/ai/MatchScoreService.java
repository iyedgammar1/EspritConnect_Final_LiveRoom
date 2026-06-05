package tn.esprit.espritconnect.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import tn.esprit.espritconnect.opportunities.dto.response.MatchScoreDTO;
import tn.esprit.espritconnect.opportunities.entity.Opportunity;
import tn.esprit.espritconnect.opportunities.entity.OpportunitySkill;
import tn.esprit.espritconnect.opportunities.entity.UserSkill;
import tn.esprit.espritconnect.opportunities.exception.OpportunityNotFoundException;
import tn.esprit.espritconnect.opportunities.repository.OpportunityRepository;
import tn.esprit.espritconnect.opportunities.repository.OpportunitySkillRepository;
import tn.esprit.espritconnect.opportunities.repository.UserSkillRepository;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Calcule un score de match (0-100) entre un user et une opportunite.
 *
 * Strategie :
 *  1. Si l'offre a des OpportunitySkills explicites : hybride (poids skills required + LLM)
 *  2. Sinon : LLM compare user skills vs description de l'offre
 *
 * Cache memoire 30 min par couple (userId, opportunityId) pour eviter les appels IA repetes.
 *
 * Feature : S-IA2 (match score)
 */
@Service
@RequiredArgsConstructor
public class MatchScoreService {

    private static final Logger log = LoggerFactory.getLogger(MatchScoreService.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final Duration CACHE_TTL = Duration.ofMinutes(30);

    private static final String SYSTEM_PROMPT = """
        Tu es un expert RH qui evalue l'adequation entre un candidat et une offre d'emploi.

        Tu recois :
        - Les competences du candidat (avec niveau + annees d'experience)
        - Le titre, la description et les competences requises de l'offre

        Ta mission : produire UNIQUEMENT du JSON valide selon ce schema :
        {
          "score": <entier 0-100>,
          "matchingSkills": ["skill1", "skill2"],
          "missingSkills": ["skill3"],
          "summary": "<une phrase concise en francais expliquant le score>"
        }

        Regles :
        - Le score reflete le pourcentage de pertinence globale (skills + experience + niveau).
        - "matchingSkills" = skills du candidat qui collent a l'offre (utiliser les noms canoniques en minuscules).
        - "missingSkills" = skills required par l'offre que le candidat n'a pas (max 5).
        - "summary" = max 200 caracteres, en francais, explicatif.
        """;

    private final AiClient ai;
    private final UserSkillRepository userSkillRepo;
    private final OpportunityRepository opportunityRepo;
    private final OpportunitySkillRepository opportunitySkillRepo;

    private final Map<String, CachedScore> cache = new ConcurrentHashMap<>();

    public MatchScoreDTO compute(Long opportunityId, Long userId) {
        // Cache hit ?
        String key = userId + ":" + opportunityId;
        CachedScore hit = cache.get(key);
        if (hit != null && hit.isFresh()) {
            return hit.score;
        }

        // Recup donnees
        Opportunity opp = opportunityRepo.findById(opportunityId)
            .orElseThrow(() -> new OpportunityNotFoundException(opportunityId));
        List<UserSkill> userSkills = userSkillRepo.findByUserId(userId);
        List<OpportunitySkill> requiredSkills = opportunitySkillRepo.findByOpportunityId(opportunityId);

        // Si user n'a aucune skill -> score 0, message explicite (pas d'appel IA, gain de cout)
        if (userSkills.isEmpty()) {
            MatchScoreDTO zero = MatchScoreDTO.builder()
                .score(0)
                .matchingSkills(List.of())
                .missingSkills(requiredSkills.stream().map(os -> os.getSkill().getName()).toList())
                .summary("Aucune compétence renseignée. Importe ton CV ou ajoute des skills sur ton profil pour voir le match.")
                .mockMode(false)
                .build();
            cache.put(key, new CachedScore(zero));
            return zero;
        }

        // Construire prompt IA
        String prompt = buildPrompt(opp, userSkills, requiredSkills);
        String json = ai.completeJson(SYSTEM_PROMPT, prompt);

        // Parser reponse IA
        MatchScoreDTO result = parseAiResponse(json, userSkills, requiredSkills);
        result.setMockMode(ai.isMockMode());

        cache.put(key, new CachedScore(result));
        return result;
    }

    /** Invalide le cache d'un user (utile si on met a jour ses skills). */
    public void invalidateCacheForUser(Long userId) {
        cache.keySet().removeIf(k -> k.startsWith(userId + ":"));
    }

    private String buildPrompt(Opportunity opp, List<UserSkill> userSkills, List<OpportunitySkill> requiredSkills) {
        StringBuilder sb = new StringBuilder();
        sb.append("=== OFFRE ===\n");
        sb.append("Titre : ").append(opp.getTitle()).append("\n");
        sb.append("Type : ").append(opp.getType()).append("\n");
        if (opp.getContractType() != null) sb.append("Contrat : ").append(opp.getContractType()).append("\n");
        sb.append("Description :\n").append(opp.getDescription()).append("\n");

        if (!requiredSkills.isEmpty()) {
            sb.append("Skills required par l'offre :\n");
            for (OpportunitySkill os : requiredSkills) {
                sb.append("  - ").append(os.getSkill().getName())
                  .append(os.getRequired() ? " (MUST-HAVE)" : " (nice-to-have)")
                  .append("\n");
            }
        }

        sb.append("\n=== CANDIDAT ===\n");
        for (UserSkill us : userSkills) {
            sb.append("  - ").append(us.getSkill().getName())
              .append(" : ").append(us.getLevel())
              .append(" (").append(us.getYearsExperience()).append(" ans)\n");
        }
        return sb.toString();
    }

    private MatchScoreDTO parseAiResponse(String json, List<UserSkill> userSkills, List<OpportunitySkill> requiredSkills) {
        try {
            JsonNode root = MAPPER.readTree(json);
            int score = clamp(root.path("score").asInt(0), 0, 100);
            List<String> matching = extractStringArray(root.path("matchingSkills"));
            List<String> missing = extractStringArray(root.path("missingSkills"));
            String summary = root.path("summary").asText("");
            if (summary.isBlank()) {
                summary = score >= 75 ? "Excellent match avec ton profil."
                      : score >= 50 ? "Match correct, quelques skills à acquérir."
                      :                "Match faible : il manque des compétences cles.";
            }
            return MatchScoreDTO.builder()
                .score(score)
                .matchingSkills(matching)
                .missingSkills(missing)
                .summary(summary)
                .build();
        } catch (Exception e) {
            log.error("Match IA JSON parse error : {}", json, e);
            // Fallback heuristique simple : ratio de skills required que le user possede
            return heuristicFallback(userSkills, requiredSkills);
        }
    }

    private MatchScoreDTO heuristicFallback(List<UserSkill> userSkills, List<OpportunitySkill> requiredSkills) {
        Set<String> userSkillNames = new HashSet<>();
        for (UserSkill us : userSkills) userSkillNames.add(us.getSkill().getName().toLowerCase(Locale.ROOT));

        List<String> matching = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        for (OpportunitySkill os : requiredSkills) {
            String n = os.getSkill().getName().toLowerCase(Locale.ROOT);
            if (userSkillNames.contains(n)) matching.add(n);
            else if (os.getRequired()) missing.add(n);
        }

        int score = requiredSkills.isEmpty() ? 50 :
            (int) Math.round(100.0 * matching.size() / requiredSkills.size());

        return MatchScoreDTO.builder()
            .score(score)
            .matchingSkills(matching)
            .missingSkills(missing)
            .summary("Score calcule par heuristique (IA indisponible).")
            .build();
    }

    private static List<String> extractStringArray(JsonNode node) {
        if (!node.isArray()) return List.of();
        List<String> out = new ArrayList<>();
        node.forEach(n -> { if (!n.asText().isBlank()) out.add(n.asText()); });
        return out;
    }

    private static int clamp(int v, int min, int max) { return Math.max(min, Math.min(max, v)); }

    private record CachedScore(MatchScoreDTO score, Instant at) {
        CachedScore(MatchScoreDTO score) { this(score, Instant.now()); }
        boolean isFresh() { return Duration.between(at, Instant.now()).compareTo(CACHE_TTL) < 0; }
    }
}
