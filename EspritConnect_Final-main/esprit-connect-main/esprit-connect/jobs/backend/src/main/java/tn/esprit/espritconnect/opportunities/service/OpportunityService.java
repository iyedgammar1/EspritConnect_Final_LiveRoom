package tn.esprit.espritconnect.opportunities.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import tn.esprit.espritconnect.opportunities.dto.request.OpportunityCreateDTO;
import tn.esprit.espritconnect.opportunities.dto.request.OpportunitySearchDTO;
import tn.esprit.espritconnect.opportunities.dto.request.OpportunityUpdateDTO;
import tn.esprit.espritconnect.opportunities.dto.response.OpportunityDetailDTO;
import tn.esprit.espritconnect.opportunities.dto.response.OpportunityListDTO;

public interface OpportunityService {
    OpportunityDetailDTO create(OpportunityCreateDTO dto, Long currentUserId);
    OpportunityDetailDTO update(Long id, OpportunityUpdateDTO dto, Long currentUserId);
    void delete(Long id, Long currentUserId);
    OpportunityDetailDTO getById(Long id, Long currentUserId);
    Page<OpportunityListDTO> list(Pageable pageable);
    Page<OpportunityListDTO> search(OpportunitySearchDTO criteria, Pageable pageable);
    Page<OpportunityListDTO> getMyOpportunities(Long userId, Pageable pageable);
    java.util.List<OpportunityListDTO> listRecent(int size);
}
