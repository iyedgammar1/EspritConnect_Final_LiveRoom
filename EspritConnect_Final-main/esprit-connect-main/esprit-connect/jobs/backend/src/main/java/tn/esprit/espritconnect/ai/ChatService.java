package tn.esprit.espritconnect.ai;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import tn.esprit.espritconnect.auth.entity.User;
import tn.esprit.espritconnect.auth.repository.UserRepository;
import tn.esprit.espritconnect.opportunities.dto.request.ChatRequest;
import tn.esprit.espritconnect.opportunities.dto.response.ChatResponse;
import tn.esprit.espritconnect.opportunities.entity.Application;
import tn.esprit.espritconnect.opportunities.entity.Bookmark;
import tn.esprit.espritconnect.opportunities.entity.Opportunity;
import tn.esprit.espritconnect.opportunities.entity.UserSkill;
import tn.esprit.espritconnect.opportunities.entity.enums.OpportunityStatus;
import tn.esprit.espritconnect.opportunities.repository.ApplicationRepository;
import tn.esprit.espritconnect.opportunities.repository.BookmarkRepository;
import tn.esprit.espritconnect.opportunities.repository.OpportunityRepository;
import tn.esprit.espritconnect.opportunities.repository.UserSkillRepository;

import java.util.*;

/**
 * Chatbot career advisor (S-IA6).
 * RAG-lite : enrichit le system prompt avec un snapshot complet du profil etudiant :
 *  - identite (prenom)
 *  - skills declarees + niveau
 *  - candidatures par statut (PENDING / REVIEWING / ACCEPTED / REJECTED)
 *  - top 3 offres en favoris
 *  - top 3 offres OPEN matchees sur ses skills (au lieu de top 3 random)
 */
@Service
@RequiredArgsConstructor
public class ChatService {

    private static final Logger log = LoggerFactory.getLogger(ChatService.class);
    private static final int MAX_HISTORY = 10;

    private static final String SYSTEM_PROMPT_TEMPLATE = """
        Tu es "Esprit Coach", coach carriere IA pour les etudiants et alumni d'ESPRIT
        (ecole d'ingenieurs en Tunisie). Tu reponds toujours en FRANCAIS.

        TON :
         - Chaleureux, direct, encourageant. Comme un grand-frere mentor.
         - Si tu connais le prenom du user, utilise-le 1x dans la 1ere reponse de la session, pas a chaque tour.
         - Pas de jargon corporate. Pas de blabla.

        DOMAINES (reste dedans, recadre poliment si hors-sujet) :
         - Orientation : stage, PFE, premier job, alternance, freelance
         - CV et lettre de motivation
         - Preparation entretien (technique + comportemental + salaire)
         - Soft skills, gestion stress, networking
         - Marche tunisien 2026 : fourchettes salariales TND, secteurs porteurs (IT, BI, devops, IA)

        STYLE DE REPONSE (TRES IMPORTANT) :
         - 60 a 90 mots max. Jamais plus.
         - Structure en 2 a 4 puces "- " quand tu listes des conseils.
         - Utilise **gras** pour les mots-cles ou actions a faire.
         - Saute des lignes pour aerer.
         - Si tu ne sais pas, dis-le. Ne jamais inventer un chiffre / une entreprise / une URL.

        ACTIONS PLATEFORME (suggere une seule quand pertinent, format strict avec crochets) :
         - [profile] importer mon CV ou voir mes skills
         - [skills-gap] plan d'apprentissage IA pour combler mes manques
         - [jobs] explorer les offres avec score Match IA
         - [my-apps] timeline de mes candidatures
         - [bookmarks] revoir mes offres favorites
         - [compare] comparer 2 ou 3 offres cote a cote

        Exemple de format d'action a la fin d'une reponse : "Tu peux [skills-gap] pour voir ton plan."

        === PROFIL DE L'UTILISATEUR ===
        %s
        """;

    private final AiClient ai;
    private final UserRepository userRepo;
    private final UserSkillRepository userSkillRepo;
    private final ApplicationRepository applicationRepo;
    private final BookmarkRepository bookmarkRepo;
    private final OpportunityRepository opportunityRepo;

    public ChatResponse reply(Long userId, ChatRequest req) {
        String systemPrompt = buildSystemPrompt(userId);

        List<Map<String, String>> messages = new ArrayList<>();
        List<ChatRequest.ChatTurn> history = req.getHistory() != null ? req.getHistory() : List.of();
        int start = Math.max(0, history.size() - MAX_HISTORY);
        for (int i = start; i < history.size(); i++) {
            ChatRequest.ChatTurn t = history.get(i);
            if (t.getContent() != null && t.getRole() != null) {
                messages.add(Map.of("role", t.getRole(), "content", t.getContent()));
            }
        }
        messages.add(Map.of("role", "user", "content", req.getMessage()));

        String reply = ai.chat(systemPrompt, messages);
        log.info("Chat reply pour user {} : {} chars", userId, reply.length());

        return ChatResponse.builder()
            .reply(reply)
            .mockMode(ai.isMockMode())
            .build();
    }

    private String buildSystemPrompt(Long userId) {
        StringBuilder ctx = new StringBuilder();

        // 1. Identite
        User u = userRepo.findById(userId).orElse(null);
        if (u != null) {
            String name = firstName(u);
            ctx.append("- Prenom : ").append(name != null ? name : "(inconnu)").append("\n");
            if (u.getEmail() != null) ctx.append("- Email : ").append(u.getEmail()).append("\n");
        }

        // 2. Skills declarees
        List<UserSkill> skills = userSkillRepo.findByUserId(userId);
        if (skills.isEmpty()) {
            ctx.append("- Skills declarees : AUCUNE. Suggere-lui [profile] pour importer son CV.\n");
        } else {
            ctx.append("- Skills (").append(skills.size()).append(") : ");
            ctx.append(String.join(", ", skills.stream()
                .limit(15)
                .map(s -> s.getSkill().getName() + " (" + s.getLevel() + ")")
                .toList()));
            ctx.append("\n");
        }

        // 3. Candidatures par statut
        List<Application> allApps = applicationRepo
            .findByCandidateId(userId, PageRequest.of(0, 100))
            .getContent();
        if (allApps.isEmpty()) {
            ctx.append("- Candidatures : aucune pour le moment.\n");
        } else {
            Map<String, Long> byStatus = new LinkedHashMap<>();
            for (Application a : allApps) {
                byStatus.merge(a.getStatus().name(), 1L, Long::sum);
            }
            ctx.append("- Candidatures (").append(allApps.size()).append(") : ");
            ctx.append(String.join(", ", byStatus.entrySet().stream()
                .map(e -> e.getValue() + " " + e.getKey())
                .toList()));
            ctx.append("\n");
        }

        // 4. Top 3 favoris
        List<Bookmark> bookmarks = bookmarkRepo.findByUserId(userId, PageRequest.of(0, 3)).getContent();
        if (!bookmarks.isEmpty()) {
            ctx.append("- Offres en favoris : ");
            ctx.append(String.join(", ", bookmarks.stream()
                .map(b -> "\"" + b.getOpportunity().getTitle() + "\" chez " + b.getOpportunity().getCompany().getName())
                .toList()));
            ctx.append("\n");
        }

        // 5. Offres OPEN matchees sur skills (au lieu de random)
        Set<String> userSkillNames = new HashSet<>();
        skills.forEach(s -> userSkillNames.add(s.getSkill().getName().toLowerCase()));
        List<Opportunity> recommended = opportunityRepo
            .findByStatus(OpportunityStatus.OPEN, PageRequest.of(0, 30))
            .getContent().stream()
            .filter(o -> Boolean.TRUE.equals(o.getCompany().getVerified()))
            .map(o -> Map.entry(o, scoreMatch(o, userSkillNames)))
            .sorted((a, b) -> Integer.compare(b.getValue(), a.getValue()))
            .limit(3)
            .map(Map.Entry::getKey)
            .toList();
        if (!recommended.isEmpty()) {
            ctx.append("- Top 3 offres matchees pour ce user : ");
            ctx.append(String.join(", ", recommended.stream()
                .map(o -> "\"" + o.getTitle() + "\" chez " + o.getCompany().getName())
                .toList()));
            ctx.append("\n");
        }

        return SYSTEM_PROMPT_TEMPLATE.formatted(ctx.toString());
    }

    /** Score simple : nombre de skills de l'offre que le user possede. */
    private int scoreMatch(Opportunity o, Set<String> userSkillNames) {
        if (userSkillNames.isEmpty() || o.getSkills() == null || o.getSkills().isEmpty()) return 0;
        int matches = 0;
        for (var os : o.getSkills()) {
            if (userSkillNames.contains(os.getSkill().getName().toLowerCase())) matches++;
        }
        return matches;
    }

    private String firstName(User u) {
        if (u.getFullName() != null && !u.getFullName().isBlank()) {
            return u.getFullName().split("\\s+")[0];
        }
        return null;
    }
}
