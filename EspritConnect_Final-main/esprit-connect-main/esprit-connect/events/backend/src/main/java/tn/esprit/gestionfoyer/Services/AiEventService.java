package tn.esprit.gestionfoyer.Services;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import tn.esprit.gestionfoyer.DTOs.AiEventRequest;
import tn.esprit.gestionfoyer.DTOs.AiImageRequest;
import tn.esprit.gestionfoyer.DTOs.AiImageResponse;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.*;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class AiEventService {

    @Value("${openai.api.key:}")
    private String openAiApiKey;

    @Value("${openai.api.base-url:https://api.groq.com/openai/v1}")
    private String openAiBaseUrl;

    @Value("${openai.model:llama-3.3-70b-versatile}")
    private String openAiModel;

    @Value("${openai.image.model:gpt-image-1}")
    private String openAiImageModel;

    @Value("${openai.enabled:true}")
    private boolean openAiEnabled;

    @Value("${ai.image.provider:real-photo}")
    private String aiImageProvider;

    @Value("${real.photo.base-url:https://loremflickr.com/1280/720}")
    private String realPhotoBaseUrl;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private static final String DEFAULT_REAL_PHOTO_BASE_URL = "https://loremflickr.com/1280/720";

    public String generateDescription(AiEventRequest request) {
        String prompt = "Rédige une description professionnelle, claire et attractive en français pour cet événement ESPRIT. "
                + "Format: 2 petits paragraphes maximum. Pas de markdown.\n"
                + textContext(request);

        return callOpenAiOrFallback(prompt, () -> fallbackDescription(request));
    }

    public String improveDescription(AiEventRequest request) {
        String prompt = "Améliore cette description d'événement en français. Garde le sens, corrige le style, rends le texte professionnel et lisible. "
                + "Format: 2 petits paragraphes maximum. Pas de markdown.\n"
                + textContext(request);

        return callOpenAiOrFallback(prompt, () -> fallbackImprove(request));
    }

    public List<String> generateTags(AiEventRequest request) {
        String prompt = "Génère exactement 6 tags courts pour cet événement. Réponds uniquement par des tags séparés par des virgules. "
                + "Exemple: Java, Spring Boot, Workshop, Backend, ESPRIT, Étudiants\n"
                + textContext(request);

        String raw = callOpenAiOrFallback(prompt, () -> String.join(", ", fallbackTags(request)));
        return normalizeTags(raw);
    }

    public AiImageResponse generateEventImage(AiImageRequest request) {
        String prompt = buildRealPhotoPrompt(request);

        if ("openai".equalsIgnoreCase(aiImageProvider) && openAiEnabled && openAiApiKey != null && !openAiApiKey.isBlank()) {
            try {
                String imageDataUrl = callOpenAiImage(prompt);
                if (imageDataUrl != null && !imageDataUrl.isBlank()) {
                    return new AiImageResponse(imageDataUrl, "openai", prompt);
                }
            } catch (Exception ignored) {
                // For demos, fallback to real stock-like image URL.
            }
        }

        String imageUrl = buildRealPhotoUrl(request);
        return new AiImageResponse(imageUrl, "real-photo-url", prompt);
    }

    private String callOpenAiOrFallback(String prompt, FallbackSupplier fallback) {
        if (!openAiEnabled || openAiApiKey == null || openAiApiKey.isBlank()) {
            return fallback.get();
        }

        try {
            RestTemplate restTemplate = new RestTemplate();

            Map<String, Object> body = new LinkedHashMap<>();
            body.put("model", openAiModel);
            body.put("temperature", 0.7);
            body.put("messages", List.of(
                    Map.of("role", "system", "content", "Tu es un assistant expert en communication événementielle universitaire."),
                    Map.of("role", "user", "content", prompt)
            ));

            org.springframework.http.HttpHeaders headers = new org.springframework.http.HttpHeaders();
            headers.setBearerAuth(openAiApiKey);
            headers.setContentType(org.springframework.http.MediaType.APPLICATION_JSON);

            org.springframework.http.HttpEntity<Map<String, Object>> entity = new org.springframework.http.HttpEntity<>(body, headers);
            String response = restTemplate.postForObject(openAiBaseUrl + "/chat/completions", entity, String.class);

            JsonNode root = objectMapper.readTree(response);
            String content = root.path("choices").path(0).path("message").path("content").asText();
            return content == null || content.isBlank() ? fallback.get() : content.trim();
        } catch (Exception e) {
            return fallback.get();
        }
    }

    private String callOpenAiImage(String prompt) throws Exception {
        RestTemplate restTemplate = new RestTemplate();

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", openAiImageModel);
        body.put("prompt", prompt);
        body.put("size", "1536x1024");

        org.springframework.http.HttpHeaders headers = new org.springframework.http.HttpHeaders();
        headers.setBearerAuth(openAiApiKey);
        headers.setContentType(org.springframework.http.MediaType.APPLICATION_JSON);

        org.springframework.http.HttpEntity<Map<String, Object>> entity = new org.springframework.http.HttpEntity<>(body, headers);
        String response = restTemplate.postForObject("https://api.openai.com/v1/images/generations", entity, String.class);

        JsonNode root = objectMapper.readTree(response);
        String b64 = root.path("data").path(0).path("b64_json").asText();
        return b64 == null || b64.isBlank() ? null : "data:image/png;base64," + b64;
    }

    private String buildRealPhotoUrl(AiImageRequest request) {
        String tags = String.join(",", buildRealPhotoTags(request));
        String safeTags = URLEncoder.encode(tags, StandardCharsets.UTF_8).replace("%2C", ",").replace("+", "%20");
        long seed = Math.abs(Objects.hash(
                tags,
                normalizeSearchText(imageContext(request)),
                request.getImageVariation(),
                safe(request.getLocation())
        ));
        String baseUrl = realPhotoBaseUrl == null || realPhotoBaseUrl.isBlank()
                ? DEFAULT_REAL_PHOTO_BASE_URL
                : realPhotoBaseUrl.replaceAll("/+$", "");

        if (baseUrl.toLowerCase(Locale.ROOT).contains("loremflickr.com")) {
            return baseUrl + "/" + safeTags + "/all?lock=" + seed;
        }

        return baseUrl + "/" + safeTags + "?lock=" + seed;
    }

    private List<String> buildRealPhotoTags(AiImageRequest request) {
        String text = normalizeSearchText(imageContext(request));
        LinkedHashSet<String> tags = new LinkedHashSet<>();

        if (containsAny(text, "football", "foot", "soccer", "futsal", "tournoi football", "tournoi de foot", "match football", "match de foot", "championnat football", "ballon rond")) {
            int variant = Math.abs(Objects.hash(text, request.getImageVariation())) % 3;
            if (variant == 0) {
                tags.addAll(List.of("soccer", "field"));
            } else if (variant == 1) {
                tags.addAll(List.of("soccer", "stadium"));
            } else {
                tags.addAll(List.of("soccer", "team"));
            }
        } else if (containsAny(text, "basket", "basketball")) {
            tags.addAll(List.of("basketball", "court"));
        } else if (containsAny(text, "tennis", "padel")) {
            tags.addAll(List.of("tennis", "court"));
        } else if (containsAny(text, "volley", "volleyball")) {
            tags.addAll(List.of("volleyball", "court"));
        } else if (containsAny(text, "gaming", "esport", "e-sport", "tournoi gaming", "video game")) {
            tags.addAll(List.of("esports", "gaming"));
        } else if (containsAny(text, "hackathon", "coding", "code", "programming", "programmation", "devfest")) {
            tags.addAll(List.of("hackathon", "laptop"));
        } else if (containsAny(text, "workshop", "atelier", "formation", "training", "bootcamp")) {
            tags.addAll(List.of("workshop", "university"));
        } else if (containsAny(text, "conference", "congres", "seminar", "seminaire", "speaker", "talk", "keynote")) {
            tags.addAll(List.of("conference", "audience", "speaker"));
        } else if (text.contains("conférence") || text.contains("conference") || text.contains("seminar") || text.contains("speaker")) {
            tags.addAll(List.of("conference", "audience", "speaker"));
        } else if (containsAny(text, "networking", "meetup", "career fair", "forum emploi", "job fair")) {
            tags.addAll(List.of("networking", "business", "people"));
        } else if (containsAny(text, "ai", "ia", "intelligence artificielle", "machine learning", "data science", "robotics", "robotique")) {
            tags.addAll(List.of("technology", "computer"));
        } else if (containsAny(text, "java", "spring", "angular", "backend", "frontend", "web", "software")) {
            tags.addAll(List.of("programming", "laptop"));
        } else {
            tags.addAll(List.of("university", "event"));
        }

        return tags.stream().limit(3).toList();
    }

    private String buildRealPhotoPrompt(AiImageRequest request) {
        String eventName = valueOrDefault(request.getName(), "university event");
        String description = summarizeForPrompt(request.getDescription(), 35);
        String eventType = String.join(", ", buildRealPhotoTags(request));

        return "Find a real photo strictly related to this event. Event name: " + eventName
                + ". Event context: " + description
                + ". Photo keywords: " + eventType
                + ". Must match the title and description. Avoid unrelated conference rooms, children, classrooms, or business meetings unless the event explicitly asks for that.";
    }

    private String imageContext(AiImageRequest request) {
        return safe(request.getName()) + " "
                + stripHtml(safe(request.getDescription())) + " "
                + safe(request.getStyleHint()) + " "
                + safe(request.getLocation());
    }

    private boolean containsAny(String text, String... values) {
        String paddedText = " " + text + " ";
        for (String value : values) {
            String normalizedValue = normalizeSearchText(value);
            if (normalizedValue.isBlank()) {
                continue;
            }
            boolean phrase = normalizedValue.contains(" ");
            if ((phrase && text.contains(normalizedValue)) || (!phrase && paddedText.contains(" " + normalizedValue + " "))) {
                return true;
            }
        }
        return false;
    }

    private String textContext(AiEventRequest request) {
        return "Nom: " + safe(request.getName()) + "\n"
                + "Lieu: " + safe(request.getLocation()) + "\n"
                + "Date début: " + safe(request.getStartDate()) + "\n"
                + "Date fin: " + safe(request.getEndDate()) + "\n"
                + "Type inscription: " + safe(request.getRegistrationOption()) + "\n"
                + "Capacité: " + (request.getMaxParticipants() == null ? "Illimitée" : request.getMaxParticipants()) + "\n"
                + "Description actuelle: " + stripHtml(safe(request.getDescription()));
    }

    private String summarizeForPrompt(String value, int maxWords) {
        String clean = stripHtml(value == null ? "" : value).trim();
        if (clean.isBlank()) {
            return "students participating in a modern academic event";
        }

        String[] words = clean.split("\\s+");
        if (words.length <= maxWords) {
            return clean;
        }

        return String.join(" ", Arrays.copyOfRange(words, 0, maxWords));
    }

    private String fallbackDescription(AiEventRequest request) {
        String name = valueOrDefault(request.getName(), "cet événement");
        String location = valueOrDefault(request.getLocation(), "ESPRIT");
        return "Participez à " + name + ", un événement organisé à " + location
                + ". Cette rencontre est pensée pour offrir aux participants une expérience enrichissante, dynamique et ouverte aux échanges.\n\n"
                + "Au programme : découverte, partage d'idées et opportunités de networking dans un cadre professionnel et convivial.";
    }

    private String fallbackImprove(AiEventRequest request) {
        String desc = stripHtml(safe(request.getDescription())).trim();
        if (desc.isBlank()) {
            return fallbackDescription(request);
        }

        return "Participez à cet événement pour vivre une expérience enrichissante autour du thème proposé. "
                + capitalize(desc) + "\n\n"
                + "Cette rencontre permettra aux participants d'échanger, d'apprendre et de développer de nouvelles opportunités dans un cadre professionnel.";
    }

    private List<String> fallbackTags(AiEventRequest request) {
        LinkedHashSet<String> tags = new LinkedHashSet<>();
        String text = (safe(request.getName()) + " " + safe(request.getDescription())).toLowerCase(Locale.ROOT);

        if (text.contains("java")) tags.add("Java");
        if (text.contains("spring")) tags.add("Spring Boot");
        if (text.contains("angular")) tags.add("Angular");
        if (text.contains("hackathon")) tags.add("Hackathon");
        if (text.contains("workshop") || text.contains("atelier")) tags.add("Workshop");
        if (text.contains("conference") || text.contains("conférence")) tags.add("Conférence");
        if (text.contains("backend")) tags.add("Backend");
        if (text.contains("frontend")) tags.add("Frontend");

        tags.add("ESPRIT");
        tags.add("Événement");
        tags.add("Étudiants");

        return tags.stream().limit(6).toList();
    }

    private List<String> normalizeTags(String raw) {
        if (raw == null || raw.isBlank()) {
            return List.of();
        }

        return Arrays.stream(raw.replace("#", "").split("[,;\n]"))
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .map(s -> s.length() > 28 ? s.substring(0, 28).trim() : s)
                .distinct()
                .limit(8)
                .toList();
    }

    private String stripHtml(String value) {
        return Pattern.compile("<[^>]*>")
                .matcher(value == null ? "" : value)
                .replaceAll(" ")
                .replaceAll("\\s+", " ")
                .trim();
    }

    private String normalizeSearchText(String value) {
        String normalized = Normalizer.normalize(value == null ? "" : value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return normalized.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9\\s-]", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private String valueOrDefault(String value, String defaultValue) {
        return value == null || value.isBlank() ? defaultValue : value;
    }

    private String capitalize(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }

        return value.substring(0, 1).toUpperCase(Locale.ROOT) + value.substring(1);
    }

    @FunctionalInterface
    private interface FallbackSupplier {
        String get();
    }
}
