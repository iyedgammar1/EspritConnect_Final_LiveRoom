package tn.esprit.espritconnect.ai;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import tn.esprit.espritconnect.auth.entity.User;
import tn.esprit.espritconnect.auth.repository.UserRepository;
import tn.esprit.espritconnect.opportunities.entity.Opportunity;
import tn.esprit.espritconnect.opportunities.entity.UserSkill;
import tn.esprit.espritconnect.opportunities.exception.OpportunityNotFoundException;
import tn.esprit.espritconnect.opportunities.repository.OpportunityRepository;
import tn.esprit.espritconnect.opportunities.repository.UserSkillRepository;

import java.util.List;

/**
 * S-IA4 : genere une lettre de motivation personnalisee pour un user candidat sur une offre.
 * Retourne le texte brut. L'utilisateur pourra l'editer avant de soumettre sa candidature.
 */
@Service
@RequiredArgsConstructor
public class CoverLetterService {

    private static final Logger log = LoggerFactory.getLogger(CoverLetterService.class);

    private static final String SYSTEM_PROMPT = """
        Tu es un coach carriere qui aide des etudiants ESPRIT (Tunisie) a rediger des lettres de motivation.
        Tu recois le profil du candidat (skills + experience) et l'offre visee.

        Ta mission : produire une lettre de motivation en FRANCAIS, prete a etre envoyee.

        Regles strictes :
        - Format : "Madame, Monsieur," / 3-4 paragraphes / "Cordialement," + nom du candidat
        - Longueur : entre 180 et 280 mots
        - Ton : professionnel mais authentique (pas trop formel)
        - Mentionne 2-3 skills du candidat les plus pertinentes pour l'offre
        - Mentionne specifiquement l'entreprise et le type de poste
        - Pas de placeholders type [Nom] : utilise les vraies infos fournies
        - Ne PAS inventer d'experiences professionnelles non mentionnees
        - Reponds UNIQUEMENT avec le texte de la lettre, sans markdown, sans intro hors lettre
        """;

    private final AiClient ai;
    private final OpportunityRepository opportunityRepo;
    private final UserRepository userRepo;
    private final UserSkillRepository userSkillRepo;

    public CoverLetterResult generate(Long opportunityId, Long userId) {
        Opportunity opp = opportunityRepo.findById(opportunityId)
            .orElseThrow(() -> new OpportunityNotFoundException(opportunityId));
        User user = userRepo.findById(userId)
            .orElseThrow(() -> new IllegalArgumentException("User introuvable : " + userId));
        List<UserSkill> skills = userSkillRepo.findByUserId(userId);

        String prompt = buildPrompt(user, opp, skills);
        String letter = ai.complete(SYSTEM_PROMPT, prompt);

        log.info("Cover letter generee pour user {} sur opp {} ({} chars)", userId, opportunityId, letter.length());
        return new CoverLetterResult(letter, ai.isMockMode());
    }

    private String buildPrompt(User user, Opportunity opp, List<UserSkill> skills) {
        StringBuilder sb = new StringBuilder();
        sb.append("=== CANDIDAT ===\n");
        sb.append("Nom : ").append(user.getFullName() != null ? user.getFullName() : user.getEmail()).append("\n");

        if (!skills.isEmpty()) {
            sb.append("Competences :\n");
            for (UserSkill us : skills) {
                sb.append("  - ").append(us.getSkill().getName())
                  .append(" (").append(us.getLevel()).append(", ")
                  .append(us.getYearsExperience()).append(" ans)\n");
            }
        }

        sb.append("\n=== OFFRE VISEE ===\n");
        sb.append("Titre : ").append(opp.getTitle()).append("\n");
        sb.append("Entreprise : ").append(opp.getCompany().getName()).append("\n");
        sb.append("Type : ").append(opp.getType());
        if (opp.getContractType() != null) sb.append(" / ").append(opp.getContractType());
        sb.append("\n");
        if (opp.getLocation() != null) sb.append("Lieu : ").append(opp.getLocation()).append("\n");
        sb.append("Description :\n").append(opp.getDescription()).append("\n");

        sb.append("\nGenere maintenant la lettre de motivation.");
        return sb.toString();
    }

    public record CoverLetterResult(String coverLetter, boolean mockMode) {}
}
