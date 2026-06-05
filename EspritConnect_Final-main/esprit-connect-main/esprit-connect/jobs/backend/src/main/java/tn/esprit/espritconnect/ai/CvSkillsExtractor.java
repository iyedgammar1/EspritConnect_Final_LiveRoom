package tn.esprit.espritconnect.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import tn.esprit.espritconnect.opportunities.dto.request.UserSkillRequest;
import tn.esprit.espritconnect.opportunities.dto.response.UserSkillDTO;
import tn.esprit.espritconnect.opportunities.entity.enums.SkillLevel;
import tn.esprit.espritconnect.opportunities.service.UserSkillService;

import java.util.ArrayList;
import java.util.List;

/**
 * Orchestrateur : CV PDF -> texte (PdfExtractor) -> IA OpenAI (AiClient.completeJson)
 * -> parsing JSON -> creation UserSkills avec fromCvExtraction=true.
 *
 * Feature : S-IA1 (extraction skills depuis CV)
 */
@Service
@RequiredArgsConstructor
public class CvSkillsExtractor {

    private static final Logger log = LoggerFactory.getLogger(CvSkillsExtractor.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static final String SYSTEM_PROMPT = """
        Tu es un expert RH spécialisé dans l'analyse de CV pour la plateforme alumni d'ESPRIT (Tunisie).
        Ta mission : extraire les compétences techniques et soft skills présentes dans le CV fourni.

        Règles :
        - Donne UNIQUEMENT du JSON valide, pas de texte hors JSON.
        - Schéma : { "skills": [{ "name": string, "category": "language"|"framework"|"tool"|"soft"|"domain", "level": "BEGINNER"|"INTERMEDIATE"|"ADVANCED"|"EXPERT", "yearsExperience": number }] }
        - Normalise les noms : minuscules, sans accents. "Spring Boot" -> "spring boot", "Java EE" -> "java ee".
        - Limite à 25 skills maximum, en priorisant les plus pertinentes pour le marché tunisien.
        - Estime le niveau d'après le contexte (durée d'expérience, projets réalisés, certifications).
        - Si yearsExperience pas clairement mentionnée, estime de 0 à 5.
        """;

    private final PdfExtractor pdfExtractor;
    private final AiClient ai;
    private final UserSkillService userSkillService;

    public ExtractionResult extractFromCv(MultipartFile cvFile, Long userId) {
        // 1. Texte du PDF
        String cvText = pdfExtractor.extractText(cvFile);
        if (cvText.isBlank()) {
            throw new IllegalArgumentException("Impossible d'extraire le texte du CV (PDF vide ou image-only ?)");
        }
        log.info("CV extrait : {} chars pour user {}", cvText.length(), userId);

        // 2. Appel IA
        String userPrompt = "Voici le contenu textuel d'un CV. Extrais-en les skills selon le schéma demandé.\n\n--- CV ---\n" + cvText;
        String json = ai.completeJson(SYSTEM_PROMPT, userPrompt);

        // 3. Parse JSON robuste (on tolere les erreurs sur des entrees individuelles)
        List<UserSkillDTO> added = new ArrayList<>();
        List<String> skipped = new ArrayList<>();
        try {
            JsonNode root = MAPPER.readTree(json);
            JsonNode skillsNode = root.path("skills");
            if (!skillsNode.isArray()) {
                throw new IllegalStateException("Reponse IA invalide : champ 'skills' absent ou non-array");
            }
            for (JsonNode s : skillsNode) {
                String name = s.path("name").asText("").trim();
                if (name.isEmpty()) continue;
                try {
                    UserSkillRequest req = UserSkillRequest.builder()
                        .skillName(name)
                        .category(emptyToNull(s.path("category").asText("")))
                        .level(parseLevel(s.path("level").asText("INTERMEDIATE")))
                        .yearsExperience(Math.min(50, Math.max(0, s.path("yearsExperience").asInt(0))))
                        .build();
                    UserSkillDTO created = userSkillService.add(userId, req, true);
                    added.add(created);
                } catch (IllegalStateException duplicate) {
                    skipped.add(name + " (deja presente)");
                } catch (Exception ex) {
                    log.warn("Skip skill '{}' : {}", name, ex.getMessage());
                    skipped.add(name);
                }
            }
        } catch (Exception e) {
            log.error("Erreur parsing JSON IA : {}", json, e);
            throw new RuntimeException("L'IA a renvoye un format inattendu. Reessaye dans quelques secondes.", e);
        }

        log.info("Extraction CV : {} skills ajoutees, {} ignorees pour user {}", added.size(), skipped.size(), userId);
        return new ExtractionResult(added, skipped, ai.isMockMode());
    }

    private static SkillLevel parseLevel(String s) {
        try { return SkillLevel.valueOf(s.toUpperCase()); }
        catch (Exception e) { return SkillLevel.INTERMEDIATE; }
    }

    private static String emptyToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.toLowerCase();
    }

    /** Resultat de l'extraction (skills ajoutees + skills ignorees pour info). */
    public record ExtractionResult(
        List<UserSkillDTO> added,
        List<String> skipped,
        boolean mockMode
    ) {}
}
