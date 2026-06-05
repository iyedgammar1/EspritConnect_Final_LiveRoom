package tn.esprit.espritconnect.opportunities.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import tn.esprit.espritconnect.opportunities.dto.request.CompanyCreateDTO;
import tn.esprit.espritconnect.opportunities.dto.response.CompanyDTO;

public interface CompanyService {
    CompanyDTO create(CompanyCreateDTO dto);
    CompanyDTO update(Long id, CompanyCreateDTO dto);
    void delete(Long id);
    CompanyDTO getById(Long id);
    Page<CompanyDTO> list(Pageable pageable);
    Page<CompanyDTO> listVerified(Boolean verified, Pageable pageable);
    CompanyDTO verify(Long id);
}
