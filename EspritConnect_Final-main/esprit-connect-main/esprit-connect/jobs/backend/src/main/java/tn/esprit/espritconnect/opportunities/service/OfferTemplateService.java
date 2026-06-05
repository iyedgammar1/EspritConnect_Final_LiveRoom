package tn.esprit.espritconnect.opportunities.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.espritconnect.auth.repository.UserRepository;
import tn.esprit.espritconnect.opportunities.entity.OfferTemplate;
import tn.esprit.espritconnect.opportunities.entity.enums.ContractType;
import tn.esprit.espritconnect.opportunities.entity.enums.OpportunityType;
import tn.esprit.espritconnect.opportunities.repository.OfferTemplateRepository;

import java.util.List;
import java.util.Map;

/** R-M5 : templates d'offres reutilisables. */
@Service @RequiredArgsConstructor @Transactional
public class OfferTemplateService {

    private final OfferTemplateRepository repo;
    private final UserRepository userRepo;

    public OfferTemplate create(Long ownerId, String name, String titleTemplate, String descriptionTemplate,
                                OpportunityType type, ContractType contractType) {
        var owner = userRepo.findById(ownerId).orElseThrow();
        return repo.save(OfferTemplate.builder()
            .owner(owner).name(name)
            .titleTemplate(titleTemplate)
            .descriptionTemplate(descriptionTemplate)
            .type(type).contractType(contractType)
            .build());
    }

    public void remove(Long id, Long userId) {
        var t = repo.findById(id).orElseThrow();
        if (!t.getOwner().getId().equals(userId)) throw new IllegalStateException("Non autorise");
        repo.delete(t);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> list(Long ownerId) {
        return repo.findByOwnerIdOrderByCreatedAtDesc(ownerId).stream()
            .map(t -> {
                java.util.Map<String, Object> m = new java.util.LinkedHashMap<>();
                m.put("id", t.getId());
                m.put("name", t.getName());
                m.put("titleTemplate", t.getTitleTemplate() == null ? "" : t.getTitleTemplate());
                m.put("descriptionTemplate", t.getDescriptionTemplate() == null ? "" : t.getDescriptionTemplate());
                m.put("type", t.getType() == null ? null : t.getType().name());
                m.put("contractType", t.getContractType() == null ? null : t.getContractType().name());
                m.put("createdAt", t.getCreatedAt());
                return m;
            }).toList();
    }
}
