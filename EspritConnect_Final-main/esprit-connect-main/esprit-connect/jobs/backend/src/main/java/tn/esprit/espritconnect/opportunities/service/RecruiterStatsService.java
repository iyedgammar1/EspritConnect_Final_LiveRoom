package tn.esprit.espritconnect.opportunities.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.espritconnect.opportunities.entity.Application;
import tn.esprit.espritconnect.opportunities.entity.Opportunity;
import tn.esprit.espritconnect.opportunities.entity.enums.ApplicationStatus;
import tn.esprit.espritconnect.opportunities.repository.ApplicationRepository;
import tn.esprit.espritconnect.opportunities.repository.OpportunityRepository;

import java.util.*;

/**
 * R-M1 (dashboard global) + R-M8 (stats par offre).
 */
@Service @RequiredArgsConstructor @Transactional(readOnly = true)
public class RecruiterStatsService {

    private final OpportunityRepository opportunityRepo;
    private final ApplicationRepository applicationRepo;

    public Map<String, Object> globalDashboard(Long recruiterUserId) {
        List<Opportunity> myOpps = opportunityRepo.findByPostedById(recruiterUserId, PageRequest.of(0, 100)).getContent();
        long totalOpps = myOpps.size();
        long openOpps = myOpps.stream().filter(o -> o.getStatus() != null && "OPEN".equals(o.getStatus().name())).count();

        long totalApps = 0, accepted = 0, rejected = 0, pending = 0, reviewing = 0;
        for (Opportunity o : myOpps) {
            for (Application a : applicationRepo.findByOpportunityId(o.getId(), PageRequest.of(0, 200)).getContent()) {
                totalApps++;
                switch (a.getStatus()) {
                    case ACCEPTED -> accepted++;
                    case REJECTED -> rejected++;
                    case PENDING -> pending++;
                    case REVIEWING -> reviewing++;
                }
            }
        }
        double avgAppsPerOpp = totalOpps == 0 ? 0 : (double) totalApps / totalOpps;
        double acceptRate = totalApps == 0 ? 0 : 100.0 * accepted / totalApps;

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalOpportunities", totalOpps);
        result.put("openOpportunities", openOpps);
        result.put("totalApplications", totalApps);
        result.put("avgApplicationsPerOpportunity", Math.round(avgAppsPerOpp * 10) / 10.0);
        result.put("byStatus", Map.of(
            "PENDING", pending,
            "REVIEWING", reviewing,
            "ACCEPTED", accepted,
            "REJECTED", rejected
        ));
        result.put("acceptanceRate", Math.round(acceptRate * 10) / 10.0);
        return result;
    }

    public Map<String, Object> opportunityStats(Long opportunityId, Long recruiterUserId) {
        Opportunity opp = opportunityRepo.findById(opportunityId).orElseThrow();
        if (!opp.getPostedBy().getId().equals(recruiterUserId)) {
            throw new IllegalStateException("Acces interdit aux stats de cette offre");
        }
        List<Application> apps = applicationRepo.findByOpportunityId(opportunityId, PageRequest.of(0, 500)).getContent();
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (ApplicationStatus s : ApplicationStatus.values()) byStatus.put(s.name(), 0L);
        apps.forEach(a -> byStatus.merge(a.getStatus().name(), 1L, Long::sum));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("opportunityId", opportunityId);
        result.put("title", opp.getTitle());
        result.put("totalApplications", apps.size());
        result.put("byStatus", byStatus);
        result.put("postedAt", opp.getPostedAt());
        result.put("expiresAt", opp.getExpiresAt());
        return result;
    }
}
