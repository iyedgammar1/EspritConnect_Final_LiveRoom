package tn.esprit.espritconnect.ai;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Endpoint de test pour verifier que l'AiClient est bien configure.
 *  GET /api/ai/ping  -> retourne {mock: true/false, model, sample}
 * A retirer apres validation Phase A.1.
 */
@RestController
@RequestMapping("/ai")
@RequiredArgsConstructor
public class AiPingController {

    private final AiClient ai;

    @GetMapping("/ping")
    public Map<String, Object> ping() {
        String sample = ai.complete(
            "Tu es un assistant pour une plateforme alumni d'ESPRIT (ecole d'ingenieurs Tunisie).",
            "Dis bonjour aux developpeurs en 1 phrase courte."
        );
        return Map.of(
            "mode", ai.isMockMode() ? "MOCK" : "OPENAI",
            "sample", sample
        );
    }
}
