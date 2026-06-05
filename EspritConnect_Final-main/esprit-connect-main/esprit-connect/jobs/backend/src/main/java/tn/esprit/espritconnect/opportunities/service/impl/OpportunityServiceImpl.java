package tn.esprit.espritconnect.opportunities.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.espritconnect.auth.entity.User;
import tn.esprit.espritconnect.auth.repository.UserRepository;
import tn.esprit.espritconnect.opportunities.dto.request.OpportunityCreateDTO;
import tn.esprit.espritconnect.opportunities.dto.request.OpportunitySearchDTO;
import tn.esprit.espritconnect.opportunities.dto.request.OpportunityUpdateDTO;
import tn.esprit.espritconnect.opportunities.dto.response.OpportunityDetailDTO;
import tn.esprit.espritconnect.opportunities.dto.response.OpportunityListDTO;
import tn.esprit.espritconnect.opportunities.entity.Company;
import tn.esprit.espritconnect.opportunities.entity.Opportunity;
import tn.esprit.espritconnect.opportunities.entity.OpportunityCategory;
import tn.esprit.espritconnect.opportunities.entity.enums.OpportunityStatus;
import tn.esprit.espritconnect.opportunities.exception.OpportunityNotFoundException;
import tn.esprit.espritconnect.opportunities.mapper.OpportunityMapper;
import tn.esprit.espritconnect.opportunities.repository.ApplicationRepository;
import tn.esprit.espritconnect.opportunities.repository.BookmarkRepository;
import tn.esprit.espritconnect.opportunities.repository.CompanyRepository;
import tn.esprit.espritconnect.opportunities.repository.OpportunityCategoryRepository;
import tn.esprit.espritconnect.opportunities.repository.OpportunityRepository;
import tn.esprit.espritconnect.opportunities.service.OpportunityService;
import tn.esprit.espritconnect.opportunities.specification.OpportunitySpecifications;

@Service
@RequiredArgsConstructor
@Transactional
public class OpportunityServiceImpl implements OpportunityService {

    private final OpportunityRepository         opportunityRepository;
    private final CompanyRepository             companyRepository;
    private final OpportunityCategoryRepository categoryRepository;
    private final ApplicationRepository         applicationRepository;
    private final BookmarkRepository            bookmarkRepository;
    private final UserRepository                userRepository;
    private final OpportunityMapper             mapper;

    @Override
    public OpportunityDetailDTO create(OpportunityCreateDTO dto, Long currentUserId) {
        Company company = companyRepository.findById(dto.getCompanyId())
            .orElseThrow(() -> new IllegalArgumentException("Company introuvable : " + dto.getCompanyId()));

        if (!Boolean.TRUE.equals(company.getVerified())) {
            throw new IllegalStateException(
                "L'entreprise \"" + company.getName() + "\" est en attente de validation. " +
                "Un administrateur doit l'approuver avant que des offres puissent y être publiées.");
        }

        OpportunityCategory category = null;
        if (dto.getCategoryId() != null) {
            category = categoryRepository.findById(dto.getCategoryId())
                .orElseThrow(() -> new IllegalArgumentException("Category introuvable : " + dto.getCategoryId()));
        }

        User postedBy = userRepository.findById(currentUserId)
            .orElseThrow(() -> new IllegalArgumentException("User introuvable : " + currentUserId));

        Opportunity opp = mapper.toEntity(dto);
        opp.setCompany(company);
        opp.setCategory(category);
        opp.setPostedBy(postedBy);
        opp.setStatus(OpportunityStatus.OPEN);

        opp = opportunityRepository.save(opp);
        return mapper.toDetailDTO(opp);
    }

    @Override
    public OpportunityDetailDTO update(Long id, OpportunityUpdateDTO dto, Long currentUserId) {
        Opportunity opp = findOrThrow(id);
        checkOwnershipOrAdmin(opp, currentUserId);

        mapper.updateEntityFromDto(dto, opp);

        if (dto.getCompanyId() != null) {
            Company newCompany = companyRepository.findById(dto.getCompanyId())
                .orElseThrow(() -> new IllegalArgumentException("Company introuvable : " + dto.getCompanyId()));
            if (!Boolean.TRUE.equals(newCompany.getVerified())) {
                throw new IllegalStateException(
                    "L'entreprise \"" + newCompany.getName() + "\" est en attente de validation.");
            }
            opp.setCompany(newCompany);
        }
        if (dto.getCategoryId() != null) {
            opp.setCategory(categoryRepository.findById(dto.getCategoryId())
                .orElseThrow(() -> new IllegalArgumentException("Category introuvable : " + dto.getCategoryId())));
        }

        return mapper.toDetailDTO(opportunityRepository.save(opp));
    }

    @Override
    public void delete(Long id, Long currentUserId) {
        Opportunity opp = findOrThrow(id);
        checkOwnershipOrAdmin(opp, currentUserId);
        opportunityRepository.delete(opp);
    }

    @Override
    @Transactional(readOnly = true)
    public OpportunityDetailDTO getById(Long id, Long currentUserId) {
        Opportunity opp = findOrThrow(id);
        OpportunityDetailDTO dto = mapper.toDetailDTO(opp);
        if (currentUserId != null) {
            dto.setAlreadyApplied(applicationRepository.existsByCandidateIdAndOpportunityId(currentUserId, id));
            dto.setBookmarked(bookmarkRepository.existsByUserIdAndOpportunityId(currentUserId, id));
        } else {
            dto.setAlreadyApplied(false);
            dto.setBookmarked(false);
        }
        return dto;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<OpportunityListDTO> list(Pageable pageable) {
        return opportunityRepository.findAll(
                OpportunitySpecifications.matches(new OpportunitySearchDTO()), pageable)
            .map(mapper::toListDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<OpportunityListDTO> search(OpportunitySearchDTO criteria, Pageable pageable) {
        return opportunityRepository.findAll(OpportunitySpecifications.matches(criteria), pageable)
            .map(mapper::toListDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<OpportunityListDTO> getMyOpportunities(Long userId, Pageable pageable) {
        return opportunityRepository.findByPostedById(userId, pageable).map(mapper::toListDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public java.util.List<OpportunityListDTO> listRecent(int size) {
        return opportunityRepository.findAll(
                OpportunitySpecifications.matches(new OpportunitySearchDTO()),
                org.springframework.data.domain.PageRequest.of(0, size,
                        org.springframework.data.domain.Sort.by(
                                org.springframework.data.domain.Sort.Direction.DESC, "postedAt")))
            .map(mapper::toListDTO)
            .getContent();
    }

    private Opportunity findOrThrow(Long id) {
        return opportunityRepository.findById(id)
            .orElseThrow(() -> new OpportunityNotFoundException(id));
    }

    private void checkOwnershipOrAdmin(Opportunity opp, Long currentUserId) {
        if (!opp.getPostedBy().getId().equals(currentUserId)) {
            throw new AccessDeniedException("Vous n'êtes pas autorisé à modifier cette opportunité");
        }
    }
}
