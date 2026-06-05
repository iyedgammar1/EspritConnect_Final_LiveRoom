package tn.esprit.espritconnect.opportunities.service.impl;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.espritconnect.opportunities.dto.request.CompanyCreateDTO;
import tn.esprit.espritconnect.opportunities.dto.response.CompanyDTO;
import tn.esprit.espritconnect.opportunities.entity.Company;
import tn.esprit.espritconnect.opportunities.mapper.CompanyMapper;
import tn.esprit.espritconnect.opportunities.repository.CompanyRepository;
import tn.esprit.espritconnect.opportunities.service.CompanyService;

@Service
@RequiredArgsConstructor
@Transactional
public class CompanyServiceImpl implements CompanyService {

    private final CompanyRepository repository;
    private final CompanyMapper     mapper;

    @Override
    public CompanyDTO create(CompanyCreateDTO dto) {
        if (repository.existsByNameIgnoreCase(dto.getName())) {
            throw new IllegalArgumentException("Une entreprise avec ce nom existe déjà : " + dto.getName());
        }
        Company company = mapper.toEntity(dto);
        company.setVerified(false);
        return mapper.toDTO(repository.save(company));
    }

    @Override
    public CompanyDTO update(Long id, CompanyCreateDTO dto) {
        Company company = findOrThrow(id);
        company.setName(dto.getName());
        company.setSector(dto.getSector());
        company.setSize(dto.getSize());
        company.setWebsite(dto.getWebsite());
        company.setDescription(dto.getDescription());
        return mapper.toDTO(repository.save(company));
    }

    @Override
    public void delete(Long id) {
        repository.delete(findOrThrow(id));
    }

    @Override
    @Transactional(readOnly = true)
    public CompanyDTO getById(Long id) {
        return mapper.toDTO(findOrThrow(id));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CompanyDTO> list(Pageable pageable) {
        return repository.findAll(pageable).map(mapper::toDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CompanyDTO> listVerified(Boolean verified, Pageable pageable) {
        return repository.findByVerified(verified, pageable).map(mapper::toDTO);
    }

    @Override
    public CompanyDTO verify(Long id) {
        Company company = findOrThrow(id);
        company.setVerified(true);
        return mapper.toDTO(repository.save(company));
    }

    private Company findOrThrow(Long id) {
        return repository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Company introuvable : id=" + id));
    }
}
