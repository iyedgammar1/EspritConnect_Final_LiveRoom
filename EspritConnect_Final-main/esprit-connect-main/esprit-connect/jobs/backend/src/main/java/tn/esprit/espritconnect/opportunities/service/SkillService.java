package tn.esprit.espritconnect.opportunities.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.espritconnect.opportunities.entity.Skill;
import tn.esprit.espritconnect.opportunities.repository.SkillRepository;

import java.util.List;
import java.util.Locale;

/**
 * Service utilitaire pour gerer les Skill (referentiel partage).
 * Normalisation systematique du nom en minuscules pour eviter les doublons.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class SkillService {

    private final SkillRepository repo;

    /**
     * Retrouve une skill par son nom OU la cree si absente. Pattern get-or-create.
     * Crucial pour S-IA1 (extraction CV) : l'IA peut suggerer "kafka" qui n'existe pas
     * encore en base -> on la cree a la volee.
     */
    public Skill findOrCreate(String rawName, String category) {
        String name = normalize(rawName);
        if (name.isEmpty()) {
            throw new IllegalArgumentException("Nom de skill vide");
        }
        return repo.findByNameIgnoreCase(name)
            .orElseGet(() -> repo.save(Skill.builder()
                .name(name)
                .category(category)
                .build()));
    }

    public Skill findOrCreate(String rawName) {
        return findOrCreate(rawName, null);
    }

    public List<Skill> autocomplete(String prefix) {
        if (prefix == null || prefix.isBlank()) return List.of();
        return repo.findTop20ByNameStartingWithIgnoreCaseOrderByName(prefix.toLowerCase(Locale.ROOT));
    }

    @Transactional(readOnly = true)
    public List<Skill> listAll() {
        return repo.findAll();
    }

    private static String normalize(String s) {
        if (s == null) return "";
        return s.trim().toLowerCase(Locale.ROOT);
    }
}
