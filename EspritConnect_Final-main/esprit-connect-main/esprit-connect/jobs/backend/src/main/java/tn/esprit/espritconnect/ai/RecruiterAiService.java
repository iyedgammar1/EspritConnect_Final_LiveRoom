package tn.esprit.espritconnect.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import tn.esprit.espritconnect.opportunities.entity.Application;
import tn.esprit.espritconnect.opportunities.entity.Opportunity;
import tn.esprit.espritconnect.opportunities.repository.ApplicationRepository;
import tn.esprit.espritconnect.opportunities.repository.OpportunityRepository;

import java.io.File;
import java.util.*;

/**
 * Agrege les 8 features IA Recruteur (R-IA1 a R-IA8).
 */
@Service @RequiredArgsConstructor
public class RecruiterAiService {

    private static final Logger log = LoggerFactory.getLogger(RecruiterAiService.class);
    private static final ObjectMapper M = new ObjectMapper();

    private final AiClient ai;
    private final PdfExtractor pdfExtractor;
    private final OpportunityRepository opportunityRepo;
    private final ApplicationRepository applicationRepo;

    /** R-IA1 : genere une description d'offre a partir du titre + skills required. */
    public Map<String, Object> generateOfferDescription(String title, String company, List<String> skills,
                                                        String contractType, String location) {
        String sys = "Tu es un recruteur expert. Redige une description d'offre d'emploi en FRANCAIS, " +
            "180-280 mots, structuree en 3 parties : (1) Presentation entreprise (2 lignes), " +
            "(2) Missions principales (puces), (3) Profil recherche (puces). Pas de markdown.";
        String user = "Titre : " + title + "\nEntreprise : " + company +
            "\nContrat : " + contractType + "\nLocalisation : " + location +
            "\nSkills required : " + String.join(", ", skills) +
            "\n\nGenere la description maintenant.";
        String text = ai.complete(sys, user);
        return Map.of("description", text, "mockMode", ai.isMockMode());
    }

    /** R-IA2 : score un candidat (Application) face a son offre. Reutilise MatchScoreService-like logic. */
    public Map<String, Object> rankApplication(Long applicationId, Long recruiterId) {
        Application app = applicationRepo.findById(applicationId).orElseThrow();
        if (!app.getOpportunity().getPostedBy().getId().equals(recruiterId)) {
            throw new IllegalStateException("Pas ton offre");
        }
        String sys = "Tu es un recruteur expert. Score sur 100 ce candidat pour cette offre, en JSON strict : " +
            "{score: 0-100, strengths: [string], weaknesses: [string], summary: \"phrase courte\"}";
        String prompt = "=== OFFRE ===\nTitre : " + app.getOpportunity().getTitle() +
            "\nDescription : " + app.getOpportunity().getDescription() +
            "\n=== CANDIDAT ===\nNom : " + (app.getCandidate().getFullName() != null ? app.getCandidate().getFullName() : app.getCandidate().getEmail()) +
            "\nLettre :\n" + (app.getCoverLetter() != null ? app.getCoverLetter() : "(non fournie)") +
            "\n\nProduis le score JSON.";
        String json = ai.completeJson(sys, prompt);
        return parseSafe(json, Map.of("score", 50, "strengths", List.of(), "weaknesses", List.of(),
            "summary", "Score indisponible.", "mockMode", ai.isMockMode()));
    }

    /** R-IA3 : resume CV en 3 lignes max. Lit le PDF du candidat (si dispo) sinon utilise la lettre. */
    public Map<String, Object> summarizeCv(Long applicationId, Long recruiterId) {
        Application app = applicationRepo.findById(applicationId).orElseThrow();
        if (!app.getOpportunity().getPostedBy().getId().equals(recruiterId)) {
            throw new IllegalStateException("Pas ton offre");
        }
        String cvText = "";
        try {
            String cvUrl = app.getCvUrl();
            if (cvUrl != null) {
                String filename = cvUrl.replaceFirst("^/(api/)?files/cvs/", "");
                if (!filename.equals(cvUrl)) {
                    File pdfFile = new File("./uploads/cvs/" + filename);
                    if (pdfFile.exists()) cvText = pdfExtractor.extractText(pdfFile);
                }
            }
        } catch (Exception e) { log.warn("CV illisible : {}", e.getMessage()); }

        if (cvText.isBlank()) {
            cvText = "(CV non lisible) Lettre de motivation : " +
                (app.getCoverLetter() != null ? app.getCoverLetter() : "absente");
        }

        String sys = "Tu es un recruteur. Resume ce CV en 3 lignes MAXIMUM, en francais. " +
            "Format : ligne 1 = profil global, ligne 2 = forces techniques, ligne 3 = experience cle.";
        String summary = ai.complete(sys, cvText);
        return Map.of("summary", summary, "mockMode", ai.isMockMode());
    }

    /** R-IA4 : suggere 5 questions d'entretien ciblees sur le candidat. */
    public Map<String, Object> suggestInterviewQuestions(Long applicationId, Long recruiterId) {
        Application app = applicationRepo.findById(applicationId).orElseThrow();
        if (!app.getOpportunity().getPostedBy().getId().equals(recruiterId)) {
            throw new IllegalStateException("Pas ton offre");
        }
        String sys = "Tu es un recruteur expert. Genere 5 questions d'entretien pertinentes en JSON : " +
            "{questions: [{type: \"technique|comportemental|culture\", question: \"...\"}]}";
        String prompt = "Offre : " + app.getOpportunity().getTitle() +
            "\nDescription offre : " + app.getOpportunity().getDescription() +
            "\nLettre candidat : " + (app.getCoverLetter() != null ? app.getCoverLetter() : "(absente)");
        String json = ai.completeJson(sys, prompt);
        return parseSafe(json, Map.of("questions", List.of(
            Map.of("type", "technique", "question", "Decris ton projet le plus ambitieux."),
            Map.of("type", "comportemental", "question", "Raconte une difficulte d'equipe surmontee.")
        ), "mockMode", ai.isMockMode()));
    }

    /** R-IA5 : detecte si une candidature semble suspecte (lettre generique, IA-generated, etc.). */
    public Map<String, Object> detectSuspiciousApplication(Long applicationId, Long recruiterId) {
        Application app = applicationRepo.findById(applicationId).orElseThrow();
        if (!app.getOpportunity().getPostedBy().getId().equals(recruiterId)) {
            throw new IllegalStateException("Pas ton offre");
        }
        String letter = app.getCoverLetter() != null ? app.getCoverLetter() : "";
        if (letter.length() < 50) {
            return Map.of("suspicious", true, "riskScore", 70,
                "reasons", List.of("Lettre tres courte (< 50 chars)"),
                "mockMode", ai.isMockMode());
        }
        String sys = "Tu analyses si une lettre de motivation est suspecte (copiee, generee par IA generique, " +
            "hors-sujet). Reponds JSON strict : {suspicious: bool, riskScore: 0-100, reasons: [string]}";
        String prompt = "Offre : " + app.getOpportunity().getTitle() + "\nLettre :\n" + letter;
        String json = ai.completeJson(sys, prompt);
        return parseSafe(json, Map.of("suspicious", false, "riskScore", 20, "reasons", List.of(),
            "mockMode", ai.isMockMode()));
    }

    /**
     * R-IA6 : benchmark salaire pour une offre.
     *
     * Strategie hybride :
     *  1. Heuristique deterministe basee sur le titre/contrat/localisation -> fourchette de base
     *     qui varie reellement avec les inputs (gere les cas senior/junior, tech rares, freelance, etc.)
     *  2. Si OpenAI dispo : on demande a l'IA d'ajuster la fourchette + justifier en 1 phrase
     *  3. Si mock : on renvoie l'heuristique avec un breakdown des regles appliquees
     */
    public Map<String, Object> salaryBenchmark(String title, String contractType, String location) {
        SalaryEstimate base = computeHeuristicSalary(title, contractType, location);

        if (ai.isMockMode()) {
            return Map.of(
                "minSalary", base.min,
                "maxSalary", base.max,
                "median", base.median,
                "currency", "TND",
                "reasoning", base.reasoning,
                "factors", base.factors,
                "confidence", "Moyenne (calcul heuristique sans IA)",
                "mockMode", true
            );
        }

        String sys = "Tu es un expert RH du marche tunisien 2026. Tu valides ou ajustes une fourchette " +
            "salaire estimee. Renvoie un JSON strict : {minSalary: number, maxSalary: number, median: number, " +
            "currency: \"TND\", reasoning: \"phrase de 20 mots max expliquant la fourchette\"}. " +
            "Salaires en TND/mois NET. Reste realiste : un stagiaire en Tunisie = 300-800 TND, " +
            "un junior dev = 1500-2500, un senior dev = 3500-5500, un lead = 6000+.";
        String prompt = "Poste : " + title + "\nContrat : " + contractType +
            "\nLocalisation : " + location +
            "\n\nEstimation algorithmique de base (a valider ou ajuster) : " +
            base.min + " - " + base.max + " TND, mediane " + base.median + " TND. " +
            "Facteurs : " + String.join(", ", base.factors);
        String json = ai.completeJson(sys, prompt);
        Map<String, Object> parsed = parseSafe(json, Map.of(
            "minSalary", base.min, "maxSalary", base.max, "median", base.median,
            "currency", "TND", "reasoning", base.reasoning
        ));
        // Ajouter le breakdown + flag
        Map<String, Object> out = new java.util.LinkedHashMap<>(parsed);
        out.put("factors", base.factors);
        out.put("confidence", "Elevee (IA + heuristique)");
        out.put("mockMode", false);
        return out;
    }

    /** Estimation purement deterministe basee sur des regles metier tunisien 2026. */
    private SalaryEstimate computeHeuristicSalary(String title, String contractType, String location) {
        String t = title == null ? "" : title.toLowerCase();
        String c = contractType == null ? "" : contractType.toUpperCase();
        String l = location == null ? "" : location.toLowerCase();
        // Tokenise pour matching exact (evite "stagiaire" -> "ia")
        Set<String> tokens = new HashSet<>(Arrays.asList(t.split("[^a-z0-9]+")));
        List<String> factors = new ArrayList<>();

        // 1. Base salariale par seniorite (TND/mois CDI dev IT)
        int base; String seniority;
        if (hasAny(tokens, "lead", "principal", "staff", "architect", "architecte")) {
            base = 6500; seniority = "Lead";
        } else if (hasAny(tokens, "senior", "expert")) {
            base = 4500; seniority = "Senior";
        } else if (hasAny(tokens, "confirme", "confirmé", "mid")) {
            base = 3000; seniority = "Confirme";
        } else if (hasAny(tokens, "junior")) {
            base = 1800; seniority = "Junior";
        } else if (hasAny(tokens, "stagiaire", "stage", "pfe", "intern", "internship")) {
            base = 500; seniority = "Stagiaire";
        } else if (t.contains("alterna")) {
            base = 1100; seniority = "Alternance";
        } else {
            base = 2400; seniority = "Profil moyen";
        }
        factors.add("Seniorite : " + seniority + " (base " + base + " TND)");

        // 2. Famille de roles (matching par token entier)
        double familyMult = 1.0;
        if (hasAny(tokens, "devops", "sre", "cloud", "kubernetes", "k8s")) {
            familyMult = 1.20; factors.add("DevOps/Cloud (+20%)");
        } else if (hasAny(tokens, "data", "ml", "ai", "datascience", "datascientist")) {
            familyMult = 1.25; factors.add("Data/IA (+25%)");
        } else if (hasAny(tokens, "security", "cyber", "pentest", "cybersecurity")) {
            familyMult = 1.30; factors.add("Cybersecurite (+30%)");
        } else if (hasAny(tokens, "mobile", "ios", "android", "flutter", "kotlin", "swift")) {
            familyMult = 1.10; factors.add("Mobile (+10%)");
        } else if (hasAny(tokens, "ux", "ui", "design", "designer")) {
            familyMult = 0.85; factors.add("Design (-15%)");
        } else if (hasAny(tokens, "rh", "marketing", "commercial", "communication", "ventes")) {
            familyMult = 0.75; factors.add("Non-tech (-25%)");
        } else if (hasAny(tokens, "dev", "developpeur", "développeur", "engineer", "ingenieur", "ingénieur")) {
            factors.add("Developpement (baseline)");
        }

        // 3. Tech multiplier : technos rares ou demandees
        String[] hotTech = {"kafka", "spark", "kubernetes", "k8s", "rust", "golang", "terraform", "snowflake", "airflow", "scala"};
        int hotCount = 0;
        for (String tech : hotTech) if (tokens.contains(tech)) hotCount++;
        if (tokens.contains("go") && !tokens.contains("django")) hotCount++; // "go" seul = golang
        double techMult = 1.0;
        if (hotCount > 0) {
            techMult = 1.0 + 0.05 * Math.min(hotCount, 3);
            factors.add(hotCount + " techno(s) hot (+" + (int)((techMult - 1) * 100) + "%)");
        }

        // 4. Multiplicateur de contrat
        double contractMult;
        switch (c) {
            case "STAGE":     contractMult = 0.30; factors.add("Contrat STAGE (-70%)"); break;
            case "ALTERNANCE":contractMult = 0.55; factors.add("Alternance (-45%)"); break;
            case "CDD":       contractMult = 0.95; factors.add("CDD (-5%)"); break;
            case "FREELANCE": contractMult = 1.45; factors.add("Freelance (+45%)"); break;
            case "CDI":       contractMult = 1.00; factors.add("CDI (baseline)"); break;
            default:          contractMult = 1.00; break;
        }

        // 5. Multiplicateur de localisation
        double locMult = 1.0;
        if (l.contains("remote") || l.contains("teletravail") || l.contains("télé") || l.contains("hybrid")) {
            locMult = 1.10; factors.add("Remote/hybride (+10%)");
        } else if (l.contains("etranger") || l.contains("france") || l.contains("europe") || l.contains("dubai") || l.contains("emirats")) {
            locMult = 2.80; factors.add("Etranger (x2.8)");
        } else if (l.contains("tunis") || l.contains("ariana") || l.contains("manouba") || l.contains("ben arous")) {
            locMult = 1.00; factors.add("Grand Tunis (baseline)");
        } else if (l.contains("sfax") || l.contains("sousse") || l.contains("nabeul") || l.contains("monastir")) {
            locMult = 0.88; factors.add("Hors Tunis (-12%)");
        } else if (!l.isBlank()) {
            locMult = 0.90; factors.add("Region (-10%)");
        }

        // 6. Calcul final
        double median = base * familyMult * techMult * contractMult * locMult;
        // Variance plus large pour les stages, plus serree pour seniors
        double variance = (seniority.equals("Stagiaire") || c.equals("STAGE")) ? 0.45 : 0.22;
        int medianI = roundTo50((int) median);
        int minI = roundTo50((int) (median * (1 - variance)));
        int maxI = roundTo50((int) (median * (1 + variance)));

        // 7. Phrase de synthese
        String reasoning = String.format(
            "Profil %s en %s a %s : mediane estimee %d TND/mois (fourchette %d-%d) sur la base de %d facteurs.",
            seniority.toLowerCase(), c.isBlank() ? "CDI" : c,
            l.isBlank() ? "Tunisie" : capitalize(l),
            medianI, minI, maxI, factors.size()
        );

        return new SalaryEstimate(minI, maxI, medianI, factors, reasoning);
    }

    private int roundTo50(int v) { return Math.max(100, Math.round(v / 50f) * 50); }
    private String capitalize(String s) {
        if (s == null || s.isBlank()) return s;
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
    private boolean hasAny(Set<String> tokens, String... keywords) {
        for (String k : keywords) if (tokens.contains(k)) return true;
        return false;
    }

    private record SalaryEstimate(int min, int max, int median, List<String> factors, String reasoning) {}

    /** R-IA7 : detecte si une offre ressemble a une existante du meme recruteur. */
    public Map<String, Object> detectDuplicates(Long opportunityId, Long recruiterId) {
        Opportunity target = opportunityRepo.findById(opportunityId).orElseThrow();
        List<Opportunity> mine = opportunityRepo.findByPostedById(recruiterId, PageRequest.of(0, 50)).getContent()
            .stream().filter(o -> !o.getId().equals(opportunityId)).toList();

        if (mine.isEmpty()) return Map.of("duplicates", List.of(), "mockMode", ai.isMockMode());

        StringBuilder ctx = new StringBuilder("Offre cible :\nTitre : " + target.getTitle() +
            "\nDescription : " + target.getDescription() + "\n\nOffres existantes :\n");
        for (Opportunity o : mine) {
            ctx.append("- ID ").append(o.getId()).append(" : \"").append(o.getTitle()).append("\"\n");
            ctx.append("  ").append(o.getDescription().substring(0, Math.min(150, o.getDescription().length()))).append("\n");
        }
        String sys = "Detecte les offres ressemblant a >70% a l'offre cible. JSON strict : " +
            "{duplicates: [{id: number, similarity: 0-100, reason: \"...\"}]}";
        String json = ai.completeJson(sys, ctx.toString());
        return parseSafe(json, Map.of("duplicates", List.of(), "mockMode", ai.isMockMode()));
    }

    /** R-IA8 : tagging automatique des skills depuis le titre + description. */
    public Map<String, Object> autoTagOffer(String title, String description) {
        String sys = "Extrais les skills (technologies/competences) requises depuis ce job. " +
            "JSON strict : {skills: [{name: string, category: \"language|framework|tool|soft|domain\", required: bool}]}";
        String prompt = "Titre : " + title + "\nDescription :\n" + description;
        String json = ai.completeJson(sys, prompt);
        return parseSafe(json, Map.of("skills", List.of(
            Map.of("name", "java", "category", "language", "required", true)
        ), "mockMode", ai.isMockMode()));
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> parseSafe(String json, Map<String, Object> fallback) {
        try {
            JsonNode root = M.readTree(json);
            Map<String, Object> map = M.convertValue(root, Map.class);
            map.put("mockMode", ai.isMockMode());
            return map;
        } catch (Exception e) {
            return fallback;
        }
    }
}
