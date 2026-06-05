package tn.esprit.espritconnect.opportunities.service;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.espritconnect.ai.MatchScoreService;
import tn.esprit.espritconnect.auth.entity.User;
import tn.esprit.espritconnect.auth.repository.UserRepository;
import tn.esprit.espritconnect.opportunities.dto.request.UserSkillRequest;
import tn.esprit.espritconnect.opportunities.dto.response.UserSkillDTO;
import tn.esprit.espritconnect.opportunities.entity.Skill;
import tn.esprit.espritconnect.opportunities.entity.UserSkill;
import tn.esprit.espritconnect.opportunities.entity.enums.SkillLevel;
import tn.esprit.espritconnect.opportunities.repository.UserSkillRepository;

import java.util.List;

/**
 * CRUD des skills d'un user. Endpoints : /api/me/skills.
 * Cible feature S-M1 (profil skills etudiant).
 */
@Service
@RequiredArgsConstructor
@Transactional
public class UserSkillService {

    private final UserSkillRepository userSkillRepo;
    private final SkillService skillService;
    private final UserRepository userRepo;
    /** @Lazy pour eviter le cycle de dependances (MatchScoreService -> UserSkillRepository). */
    @Lazy private final MatchScoreService matchScoreService;

    public UserSkillDTO add(Long userId, UserSkillRequest req, boolean fromCv) {
        User user = userRepo.findById(userId)
            .orElseThrow(() -> new IllegalArgumentException("User introuvable : " + userId));

        Skill skill = skillService.findOrCreate(req.getSkillName(), req.getCategory());

        // anti-doublon
        if (userSkillRepo.existsByUserIdAndSkillId(userId, skill.getId())) {
            throw new IllegalStateException("Cette skill est deja dans votre profil : " + skill.getName());
        }

        UserSkill us = UserSkill.builder()
            .user(user)
            .skill(skill)
            .level(req.getLevel() != null ? req.getLevel() : SkillLevel.INTERMEDIATE)
            .yearsExperience(req.getYearsExperience() != null ? req.getYearsExperience() : 0)
            .fromCvExtraction(fromCv)
            .build();

        UserSkillDTO dto = toDto(userSkillRepo.save(us));
        matchScoreService.invalidateCacheForUser(userId);
        return dto;
    }

    public UserSkillDTO update(Long userId, Long userSkillId, UserSkillRequest req) {
        UserSkill us = userSkillRepo.findById(userSkillId)
            .orElseThrow(() -> new IllegalArgumentException("UserSkill introuvable : " + userSkillId));

        if (!us.getUser().getId().equals(userId)) {
            throw new IllegalStateException("Vous ne pouvez modifier que vos propres skills");
        }

        if (req.getLevel() != null) us.setLevel(req.getLevel());
        if (req.getYearsExperience() != null) us.setYearsExperience(req.getYearsExperience());

        UserSkillDTO dto = toDto(userSkillRepo.save(us));
        matchScoreService.invalidateCacheForUser(userId);
        return dto;
    }

    public void remove(Long userId, Long userSkillId) {
        UserSkill us = userSkillRepo.findById(userSkillId)
            .orElseThrow(() -> new IllegalArgumentException("UserSkill introuvable : " + userSkillId));

        if (!us.getUser().getId().equals(userId)) {
            throw new IllegalStateException("Vous ne pouvez retirer que vos propres skills");
        }

        userSkillRepo.delete(us);
        matchScoreService.invalidateCacheForUser(userId);
    }

    @Transactional(readOnly = true)
    public List<UserSkillDTO> listForUser(Long userId) {
        return userSkillRepo.findByUserId(userId).stream()
            .map(this::toDto)
            .toList();
    }

    /** Helper mapping entity -> DTO (volontairement local, pas de MapStruct dedie). */
    private UserSkillDTO toDto(UserSkill us) {
        return UserSkillDTO.builder()
            .id(us.getId())
            .skillId(us.getSkill().getId())
            .skillName(us.getSkill().getName())
            .skillCategory(us.getSkill().getCategory())
            .level(us.getLevel())
            .yearsExperience(us.getYearsExperience())
            .fromCvExtraction(us.getFromCvExtraction())
            .build();
    }
}
