package tn.esprit.espritconnect.opportunities.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import tn.esprit.espritconnect.auth.entity.User;
import tn.esprit.espritconnect.auth.repository.UserRepository;
import tn.esprit.espritconnect.opportunities.dto.request.ApplicationCreateDTO;
import tn.esprit.espritconnect.opportunities.dto.response.ApplicationDTO;
import tn.esprit.espritconnect.opportunities.entity.Application;
import tn.esprit.espritconnect.opportunities.entity.Opportunity;
import tn.esprit.espritconnect.opportunities.entity.enums.ApplicationStatus;
import tn.esprit.espritconnect.opportunities.entity.enums.OpportunityStatus;
import tn.esprit.espritconnect.opportunities.exception.DuplicateApplicationException;
import tn.esprit.espritconnect.opportunities.exception.InvalidStatusTransitionException;
import tn.esprit.espritconnect.opportunities.exception.OpportunityNotFoundException;
import tn.esprit.espritconnect.opportunities.mapper.ApplicationMapper;
import tn.esprit.espritconnect.opportunities.repository.ApplicationRepository;
import tn.esprit.espritconnect.opportunities.repository.OpportunityRepository;
import tn.esprit.espritconnect.opportunities.service.ApplicationService;
import tn.esprit.espritconnect.opportunities.service.FileStorageService;

@Service
@RequiredArgsConstructor
@Transactional
public class ApplicationServiceImpl implements ApplicationService {

    private final ApplicationRepository  applicationRepository;
    private final OpportunityRepository  opportunityRepository;
    private final UserRepository         userRepository;
    private final FileStorageService     fileStorageService;
    private final ApplicationMapper      mapper;

    @Override
    public ApplicationDTO apply(Long opportunityId, ApplicationCreateDTO dto,
                                MultipartFile cvFile, Long candidateId) {

        Opportunity opp = opportunityRepository.findById(opportunityId)
            .orElseThrow(() -> new OpportunityNotFoundException(opportunityId));

        if (opp.getStatus() != OpportunityStatus.OPEN) {
            throw new IllegalStateException("Cette offre n'est plus ouverte");
        }

        if (applicationRepository.existsByCandidateIdAndOpportunityId(candidateId, opportunityId)) {
            throw new DuplicateApplicationException(opportunityId);
        }

        String cvUrl = fileStorageService.storeCv(cvFile, candidateId);

        User candidate = userRepository.findById(candidateId)
            .orElseThrow(() -> new IllegalArgumentException("User introuvable : " + candidateId));

        Application app = Application.builder()
            .opportunity(opp)
            .candidate(candidate)
            .cvUrl(cvUrl)
            .coverLetter(dto != null ? dto.getCoverLetter() : null)
            .status(ApplicationStatus.PENDING)
            .build();

        app = applicationRepository.save(app);
        return mapper.toDTO(app);
    }

    @Override
    public ApplicationDTO updateStatus(Long applicationId, ApplicationStatus newStatus, Long currentUserId) {
        Application app = applicationRepository.findById(applicationId)
            .orElseThrow(() -> new IllegalArgumentException("Application introuvable : " + applicationId));

        if (!app.getOpportunity().getPostedBy().getId().equals(currentUserId)) {
            throw new AccessDeniedException("Seul l'auteur de l'offre peut modifier le statut");
        }

        if (!app.getStatus().canTransitionTo(newStatus)) {
            throw new InvalidStatusTransitionException(app.getStatus(), newStatus);
        }

        app.setStatus(newStatus);
        return mapper.toDTO(applicationRepository.save(app));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ApplicationDTO> getMyApplications(Long candidateId, Pageable pageable) {
        return applicationRepository.findByCandidateId(candidateId, pageable).map(mapper::toDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ApplicationDTO> getApplicationsForOpportunity(Long opportunityId, Long currentUserId, Pageable pageable) {
        Opportunity opp = opportunityRepository.findById(opportunityId)
            .orElseThrow(() -> new OpportunityNotFoundException(opportunityId));

        if (!opp.getPostedBy().getId().equals(currentUserId)) {
            throw new AccessDeniedException("Seul l'auteur de l'offre peut consulter les candidatures");
        }

        return applicationRepository.findByOpportunityId(opportunityId, pageable).map(mapper::toDTO);
    }
}
