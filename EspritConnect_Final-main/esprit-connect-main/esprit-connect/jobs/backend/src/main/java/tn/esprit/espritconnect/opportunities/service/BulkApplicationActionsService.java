package tn.esprit.espritconnect.opportunities.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.espritconnect.opportunities.entity.Application;
import tn.esprit.espritconnect.opportunities.entity.enums.ApplicationStatus;
import tn.esprit.espritconnect.opportunities.repository.ApplicationRepository;

import java.util.List;
import java.util.Map;

/** R-M6 : actions en masse sur candidatures (rejeter plusieurs d'un coup, etc.). */
@Service @RequiredArgsConstructor @Transactional
public class BulkApplicationActionsService {

    private final ApplicationRepository repo;

    /** Met a jour le statut de plusieurs applications. Ignore celles dont l'offre n'appartient pas au user. */
    public Map<String, Object> bulkUpdateStatus(List<Long> applicationIds, ApplicationStatus newStatus, Long recruiterId) {
        int updated = 0, skipped = 0;
        for (Long id : applicationIds) {
            Application a = repo.findById(id).orElse(null);
            if (a == null) { skipped++; continue; }
            if (!a.getOpportunity().getPostedBy().getId().equals(recruiterId)) { skipped++; continue; }
            if (!a.getStatus().canTransitionTo(newStatus)) { skipped++; continue; }
            a.setStatus(newStatus);
            repo.save(a);
            updated++;
        }
        return Map.of("updated", updated, "skipped", skipped, "total", applicationIds.size());
    }
}
