package tn.esprit.espritconnect.opportunities.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.espritconnect.opportunities.entity.Skill;
import tn.esprit.espritconnect.opportunities.service.SkillService;

import java.util.List;

/**
 * Endpoints publics du referentiel Skill.
 *  GET /api/skills?prefix=ja   -> autocomplete (top 20)
 *  GET /api/skills/all          -> liste complete (pour selects, debug)
 */
@RestController
@RequestMapping("/skills")
@RequiredArgsConstructor
public class SkillController {

    private final SkillService service;

    @GetMapping
    public ResponseEntity<List<Skill>> autocomplete(@RequestParam(required = false, defaultValue = "") String prefix) {
        return ResponseEntity.ok(service.autocomplete(prefix));
    }

    @GetMapping("/all")
    public ResponseEntity<List<Skill>> all() {
        return ResponseEntity.ok(service.listAll());
    }
}
