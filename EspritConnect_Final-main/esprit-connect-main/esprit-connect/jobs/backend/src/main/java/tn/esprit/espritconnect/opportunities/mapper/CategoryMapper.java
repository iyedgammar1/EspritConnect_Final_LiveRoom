package tn.esprit.espritconnect.opportunities.mapper;

import org.mapstruct.Mapper;
import tn.esprit.espritconnect.opportunities.dto.response.CategoryDTO;
import tn.esprit.espritconnect.opportunities.entity.OpportunityCategory;

@Mapper(componentModel = "spring")
public interface CategoryMapper {
    CategoryDTO toDTO(OpportunityCategory category);
}
