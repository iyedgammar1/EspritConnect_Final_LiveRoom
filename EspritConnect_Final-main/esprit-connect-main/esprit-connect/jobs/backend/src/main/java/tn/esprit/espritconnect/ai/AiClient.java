package tn.esprit.espritconnect.ai;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Client OpenAI mutualise pour toutes les features IA du module.
 *
 * Modes automatiques :
 *  - PROD : cle definie via OPENAI_API_KEY (lue depuis .env) -> appels reels
 *  - MOCK : cle absente OU quota epuise (429) -> reponse stub realiste
 *
 * Doc API : https://platform.openai.com/docs/api-reference/chat
 */
@Service
public class AiClient {

    private static final Logger log = LoggerFactory.getLogger(AiClient.class);

    private final String apiKey;
    private final String model;
    private final RestClient http;
    // Instant until which real API calls are paused after a 429 (resets automatically)
    private volatile Instant rateLimitedUntil = Instant.EPOCH;

    public AiClient(
        @Value("${openai.api.key:}") String apiKey,
        @Value("${openai.api.base-url:https://api.openai.com/v1}") String baseUrl,
        @Value("${openai.api.model:gpt-4o-mini}") String model
    ) {
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.model = model;
        this.http = RestClient.builder()
            .baseUrl(baseUrl)
            .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
            .build();

        if (this.apiKey.isEmpty()) {
            log.warn("OPENAI_API_KEY non definie - AiClient fonctionne en mode MOCK (reponses stubees)");
        } else {
            log.info("AiClient configure avec OpenAI ({})", this.model);
        }
    }

    public boolean isMockMode() { return apiKey.isEmpty() || Instant.now().isBefore(rateLimitedUntil); }

    /** Reponse texte libre. */
    public String complete(String systemPrompt, String userPrompt) {
        if (isMockMode()) return mockResponse(userPrompt);
        return callOpenAi(systemPrompt, userPrompt, false);
    }

    /**
     * Chat multi-turn pour le chatbot (S-IA6).
     * messages = liste de Map<"role", "user|assistant", "content", "...">
     */
    public String chat(String systemPrompt, List<Map<String, String>> messages) {
        if (isMockMode()) {
            // dernier message user = base du mock
            String lastUser = messages.stream()
                .filter(m -> "user".equals(m.get("role")))
                .reduce((a, b) -> b)
                .map(m -> m.get("content"))
                .orElse("");
            return mockChatResponse(lastUser);
        }

        try {
            java.util.List<Map<String, Object>> allMessages = new java.util.ArrayList<>();
            allMessages.add(Map.of("role", "system", "content", systemPrompt == null ? "" : systemPrompt));
            for (Map<String, String> m : messages) {
                allMessages.add(Map.of("role", m.get("role"), "content", m.get("content")));
            }

            Map<String, Object> body = Map.of(
                "model", model,
                "messages", allMessages,
                "temperature", 0.6
            );

            Map<?, ?> resp = http.post()
                .uri("/chat/completions")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                .body(body)
                .retrieve()
                .body(Map.class);

            return extractContent(resp);
        } catch (HttpClientErrorException e) {
            log.error("OpenAI chat error : {}", e.getStatusCode());
            if (e.getStatusCode().value() == 429) {
                log.warn("Groq rate-limit (429) sur chat - pause MOCK 60s puis reprise automatique");
                rateLimitedUntil = Instant.now().plusSeconds(60);
                String last = messages.isEmpty() ? "" : messages.get(messages.size() - 1).get("content");
                return mockChatResponse(last);
            }
            throw new RuntimeException("Erreur chat: " + e.getStatusCode(), e);
        }
    }

    private String mockChatResponse(String lastUserMsg) {
        String low = lastUserMsg == null ? "" : lastUserMsg.toLowerCase();
        if (low.contains("stage") || low.contains("pfe")) {
            return "Pour un stage PFE en IT, je te conseille de cibler les offres avec score Match ≥ 70%. Renforce Spring Boot et Docker, ils sont demandés sur 80% des offres. Vise les entreprises vérifiées (badge bleu) en priorité. (mode mock)";
        }
        if (low.contains("cv") || low.contains("profil")) {
            return "Bon CV alumni : 1 page max, expériences avec impact mesurable, projets GitHub linkés, skills triées par expertise. Importe ton CV depuis /me/profile pour que je l'analyse précisément. (mode mock)";
        }
        if (low.contains("entretien") || low.contains("interview")) {
            return "Pour un entretien : 1) Connais bien l'entreprise (badge vérifiée = leader Tunisie), 2) Prépare 3 projets STAR à raconter, 3) Pose 2 questions techniques + 1 question culture. (mode mock)";
        }
        if (low.contains("salaire")) {
            return "En Tunisie 2026, fourchettes : Stage 300-800 TND, Junior dev 1500-2500, Senior dev 3500-5500, Lead 6000+. Négocie 10-15% au-dessus de l'offre initiale si tu as 2+ skills required. (mode mock)";
        }
        return "Bonjour ! Je suis ton coach carrière IA. Pose-moi des questions sur les offres, ton profil, les entretiens ou le marché du travail. (Mode démo - ajoute du crédit OpenAI pour des réponses personnalisées)";
    }

    public String complete(String userPrompt) {
        return complete(null, userPrompt);
    }

    /** Force JSON valide en sortie (pour parsing structure). */
    public String completeJson(String systemPrompt, String userPrompt) {
        if (isMockMode()) {
            // Utiliser le meme dispatcher intelligent que complete(), il retourne du JSON realiste
            // pour les prompts de match / extraction CV / etc.
            return mockResponse(userPrompt);
        }
        return callOpenAi(systemPrompt, userPrompt, true);
    }

    private String callOpenAi(String systemPrompt, String userPrompt, boolean jsonMode) {
        Map<String, Object> messageSystem = Map.of(
            "role", "system",
            "content", systemPrompt == null ? "" : systemPrompt + (jsonMode ? "\n\nReply ONLY with valid JSON, no markdown fences, no commentary." : "")
        );
        Map<String, Object> messageUser = Map.of("role", "user", "content", userPrompt);

        Map<String, Object> body;
        if (jsonMode) {
            body = Map.of(
                "model", model,
                "messages", List.of(messageSystem, messageUser),
                "temperature", 0.2,
                "response_format", Map.of("type", "json_object")
            );
        } else {
            body = Map.of(
                "model", model,
                "messages", List.of(messageSystem, messageUser),
                "temperature", 0.4
            );
        }

        try {
            Map<?, ?> resp = http.post()
                .uri("/chat/completions")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                .body(body)
                .retrieve()
                .body(Map.class);

            return extractContent(resp);
        } catch (HttpClientErrorException e) {
            log.error("OpenAI HTTP error : {} - body: {}", e.getStatusCode(), e.getResponseBodyAsString());
            // Quota epuise -> bascule en MOCK silencieusement (l'app reste fonctionnelle)
            if (e.getStatusCode().value() == 429) {
                log.warn("Groq rate-limit (429) - pause MOCK 60s puis reprise automatique");
                rateLimitedUntil = Instant.now().plusSeconds(60);
                return mockResponse(userPrompt);
            }
            throw new RuntimeException("Echec appel OpenAI: " + e.getStatusCode() + " - " + e.getResponseBodyAsString(), e);
        } catch (Exception e) {
            log.error("AiClient erreur inattendue", e);
            throw new RuntimeException("Erreur AiClient: " + e.getMessage(), e);
        }
    }

    @SuppressWarnings("unchecked")
    private String extractContent(Map<?, ?> resp) {
        if (resp == null) return "";
        List<Map<String, Object>> choices = (List<Map<String, Object>>) resp.get("choices");
        if (choices == null || choices.isEmpty()) return "";
        Map<String, Object> message = (Map<String, Object>) choices.get(0).get("message");
        if (message == null) return "";
        Object content = message.get("content");
        return content == null ? "" : content.toString();
    }

    /** Reponse stub deterministe pour mode hors-ligne ou quota epuise. */
    private String mockResponse(String userPrompt) {
        String p = userPrompt == null ? "" : userPrompt.toLowerCase();

        // ===== Mocks Recruteur (Phase C) =====
        if (p.contains("score sur 100 ce candidat") || p.contains("strengths") || p.contains("weaknesses")) {
            return "{\"score\":72,\"strengths\":[\"Maitrise Java/Spring\",\"Bonne lettre structuree\"]," +
                "\"weaknesses\":[\"Pas d'experience Kafka\",\"Pas de projet open-source visible\"]," +
                "\"summary\":\"Candidat solide, profil junior+ adapte au poste. (mock)\"}";
        }
        if (p.contains("questions d'entretien") || p.contains("5 questions")) {
            return "{\"questions\":[" +
                "{\"type\":\"technique\",\"question\":\"Decris une API REST que tu as construite et les choix d'architecture.\"}," +
                "{\"type\":\"technique\",\"question\":\"Comment securises-tu une route Spring Boot avec JWT ?\"}," +
                "{\"type\":\"comportemental\",\"question\":\"Raconte un conflit en equipe et comment tu l'as gere.\"}," +
                "{\"type\":\"culture\",\"question\":\"Pourquoi cette entreprise plutot qu'une autre ?\"}," +
                "{\"type\":\"technique\",\"question\":\"Difference entre @Component, @Service et @Repository ?\"}" +
                "]}";
        }
        if (p.contains("lettre de motivation est suspecte") || p.contains("suspicious")) {
            return "{\"suspicious\":false,\"riskScore\":25,\"reasons\":[\"Lettre coherente avec l'offre\",\"Style personnel\"]}";
        }
        if (p.contains("fourchette de salaire") || p.contains("minsalary")) {
            return "{\"minSalary\":1800,\"maxSalary\":3200,\"median\":2400,\"currency\":\"TND\"," +
                "\"reasoning\":\"Marche tunisien 2026, fourchette pour profil junior-confirme en IT.\"}";
        }
        if (p.contains("offres ressemblant") || p.contains("similarity")) {
            return "{\"duplicates\":[]}";
        }
        if (p.contains("extrais les skills") && p.contains("required")) {
            return "{\"skills\":[" +
                "{\"name\":\"java\",\"category\":\"language\",\"required\":true}," +
                "{\"name\":\"spring boot\",\"category\":\"framework\",\"required\":true}," +
                "{\"name\":\"mysql\",\"category\":\"tool\",\"required\":false}" +
                "]}";
        }
        if (p.contains("genere la description") || p.contains("redige une description") || p.contains("missions principales")) {
            return "Notre entreprise, leader sur son secteur, recherche un(e) talent passionne(e) pour rejoindre notre equipe technique.\n\n" +
                "Missions principales :\n" +
                "- Concevoir et developper des fonctionnalites backend en Java/Spring Boot\n" +
                "- Participer aux revues de code et aux ceremonies agiles\n" +
                "- Collaborer avec les equipes produit et QA\n\n" +
                "Profil recherche :\n" +
                "- Solide maitrise de Java et Spring Boot\n" +
                "- Connaissance des bases de donnees relationnelles\n" +
                "- Esprit d'equipe et methodologies agiles\n" +
                "- Anglais professionnel\n\n(mock)";
        }
        if (p.contains("resume ce cv") || (p.contains("3 lignes") && p.contains("recruteur"))) {
            return "Profil global : developpeur junior+ avec 2-3 ans d'experience IT, oriente backend.\n" +
                "Forces techniques : Java, Spring Boot, MySQL, integration REST.\n" +
                "Experience cle : stage PFE + 1 mission en entreprise sur un projet Spring. (mock)";
        }

        // ORDRE IMPORTANT : detecter les prompts les plus specifiques en PREMIER.
        // Cover letter (S-IA4) : prompt contient "lettre de motivation" ou "OFFRE VISEE" (unique)
        if (p.contains("lettre de motivation") || p.contains("=== offre visee ===") || p.contains("cordialement")) {
            return "Madame, Monsieur,\n\n" +
                "C'est avec un grand interet que je me permets de vous adresser ma candidature au poste propose au sein de votre entreprise. " +
                "Etudiant a l'ESPRIT, je suis particulierement attire par les missions que vous offrez et par la dimension technique du poste.\n\n" +
                "Mon parcours m'a permis d'acquerir une solide maitrise de Java et Spring Boot (3 ans), ainsi que d'Angular et MySQL. " +
                "J'ai egalement une experience pratique des methodologies Agile et de l'utilisation de Docker, qui correspondent aux exigences de votre offre.\n\n" +
                "Rejoindre votre equipe representerait pour moi une opportunite unique d'apprendre aux cotes de professionnels experimentes et de contribuer concretement a vos projets. " +
                "Je suis convaincu que mon profil et ma motivation seront un atout pour votre structure.\n\n" +
                "Je serais ravi de pouvoir echanger lors d'un entretien sur ma candidature.\n\n" +
                "Cordialement,\n" +
                "[Ton nom]\n\n" +
                "(Lettre generee en mode MOCK - ajoute du credit OpenAI pour une lettre vraiment personnalisee)";
        }
        // Gap analysis (S-IA5) : contient "plan d'apprentissage" ou "skills manquantes"
        if (p.contains("plan d'apprentissage") || p.contains("apprentissage") || p.contains("frequence d'apparition")) {
            return "{\"summary\":\"Voici les 3 priorites d'apprentissage pour matcher tes offres ciblees (mock).\"," +
                "\"items\":[" +
                "{\"skill\":\"kafka\",\"category\":\"tool\",\"recommendations\":[\"Tutoriel officiel Apache Kafka\",\"Construire un producer+consumer en Java\",\"Cours Udemy 'Kafka for Developers'\"],\"estimatedLearningTime\":\"3 semaines\"}," +
                "{\"skill\":\"docker\",\"category\":\"tool\",\"recommendations\":[\"Docker Get Started officiel\",\"Containeriser un projet Spring Boot\",\"Lire 'Docker Deep Dive' de Nigel Poulton\"],\"estimatedLearningTime\":\"2 semaines\"}," +
                "{\"skill\":\"kubernetes\",\"category\":\"tool\",\"recommendations\":[\"Kubernetes Basics sur kubernetes.io\",\"Deployer un cluster minikube local\",\"Certification CKAD apres pratique\"],\"estimatedLearningTime\":\"2 mois\"}" +
                "]}";
        }
        // Match score (S-IA2) : prompt contient les sections === OFFRE === et === CANDIDAT ===
        if (p.contains("=== candidat ===") || p.contains("=== offre ===") || p.contains("adequation")) {
            return "{\"score\":78,\"matchingSkills\":[\"java\",\"spring boot\",\"angular\",\"mysql\"]," +
                "\"missingSkills\":[\"kafka\",\"docker\",\"kubernetes\"]," +
                "\"summary\":\"Tres bon match : tes skills Java/Spring/Angular collent. Il manque Kafka, Docker, K8s. (mock)\"}";
        }
        if (p.contains("cv") || p.contains("skills") || p.contains("competence")) {
            // Format attendu par CvSkillsExtractor : { skills: [{ name, category, level, yearsExperience }] }
            return "{\"skills\":[" +
                "{\"name\":\"java\",\"category\":\"language\",\"level\":\"EXPERT\",\"yearsExperience\":3}," +
                "{\"name\":\"spring boot\",\"category\":\"framework\",\"level\":\"ADVANCED\",\"yearsExperience\":2}," +
                "{\"name\":\"mysql\",\"category\":\"tool\",\"level\":\"INTERMEDIATE\",\"yearsExperience\":2}," +
                "{\"name\":\"angular\",\"category\":\"framework\",\"level\":\"ADVANCED\",\"yearsExperience\":2}," +
                "{\"name\":\"docker\",\"category\":\"tool\",\"level\":\"INTERMEDIATE\",\"yearsExperience\":1}," +
                "{\"name\":\"agile\",\"category\":\"soft\",\"level\":\"ADVANCED\",\"yearsExperience\":3}" +
                "]}";
        }
        if (p.contains("lettre") || p.contains("motivation") || p.contains("cover")) {
            return "Madame, Monsieur,\n\nFort de mes 2 ans d experience en Java et Spring Boot, je postule avec enthousiasme a votre offre. (reponse mock - configurer OPENAI_API_KEY + credits pour reponse reelle)\n\nCordialement.";
        }
        if (p.contains("match") || p.contains("score")) {
            return "{\"score\":75,\"matchingSkills\":[\"java\",\"spring boot\"],\"missingSkills\":[\"kafka\"],\"summary\":\"Bon match (reponse mock).\"}";
        }
        return "(Mode mock active - configurer OPENAI_API_KEY + ajouter du credit OpenAI pour vraies reponses IA)";
    }
}
