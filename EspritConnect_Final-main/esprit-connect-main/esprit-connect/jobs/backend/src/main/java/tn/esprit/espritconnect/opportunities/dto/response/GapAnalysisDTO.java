package tn.esprit.espritconnect.opportunities.dto.response;

import lombok.*;

import java.util.List;

/**
 * Resultat de l'analyse des skills manquantes pour le user (S-IA5).
 */
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class GapAnalysisDTO {

    /** Nombre total d'offres prises en compte (bookmarks + candidatures). */
    private int opportunitiesAnalyzed;

    /** Synthese 1-2 phrases generee par l'IA expliquant le gap global. */
    private String summary;

    /** Top skills manquantes triees par frequence + recommandations IA. */
    private List<GapItem> topGaps;

    /** true si reponse stubee (pas d'appel IA reel). */
    private boolean mockMode;

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class GapItem {
        /** Nom canonique de la skill (minuscules). */
        private String skill;
        /** Categorie ("language", "framework", "tool", "soft", "domain"). */
        private String category;
        /** Combien d'offres dans le panel demandent cette skill. */
        private int frequency;
        /** Pourcentage d'offres concernees. */
        private int percentage;
        /** Recommandations IA pour apprendre cette skill (3 max). */
        private List<String> recommendations;
        /** Estimation difficulte/temps : "1 semaine", "1 mois", "3 mois". */
        private String estimatedLearningTime;
    }
}
