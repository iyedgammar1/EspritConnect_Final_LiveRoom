package tn.esprit.espritconnect.opportunities.dto.response;

import lombok.*;

import java.util.List;

/**
 * Resultat d'un calcul de match entre un user et une opportunite (S-IA2).
 */
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class MatchScoreDTO {

    /** Score de matching entre 0 et 100. */
    private int score;

    /** Skills que le candidat possede ET requises par l'offre. */
    private List<String> matchingSkills;

    /** Skills required par l'offre mais que le candidat n'a pas. */
    private List<String> missingSkills;

    /** Synthese 1-2 phrases generee par l'IA expliquant le score. */
    private String summary;

    /** true si reponse stubee (pas d'appel IA reel - utile pour transparence UI). */
    private boolean mockMode;
}
