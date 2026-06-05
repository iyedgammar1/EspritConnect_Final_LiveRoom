package tn.esprit.espritconnect.opportunities.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;
import tn.esprit.espritconnect.opportunities.dto.request.ApplicationCreateDTO;
import tn.esprit.espritconnect.opportunities.dto.response.ApplicationDTO;
import tn.esprit.espritconnect.opportunities.entity.enums.ApplicationStatus;

public interface ApplicationService {

    ApplicationDTO apply(Long opportunityId, ApplicationCreateDTO dto,
                         MultipartFile cvFile, Long candidateId);

    ApplicationDTO updateStatus(Long applicationId, ApplicationStatus newStatus, Long currentUserId);

    Page<ApplicationDTO> getMyApplications(Long candidateId, Pageable pageable);

    Page<ApplicationDTO> getApplicationsForOpportunity(Long opportunityId, Long currentUserId, Pageable pageable);
}
