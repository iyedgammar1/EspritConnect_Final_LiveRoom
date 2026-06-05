package tn.esprit.espritconnect.opportunities.mapper;

import org.mapstruct.*;
import tn.esprit.espritconnect.opportunities.dto.request.CompanyCreateDTO;
import tn.esprit.espritconnect.opportunities.dto.response.CompanyDTO;
import tn.esprit.espritconnect.opportunities.entity.Company;

@Mapper(componentModel = "spring",
        nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface CompanyMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "verified", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "logoUrl", ignore = true)
    @Mapping(target = "opportunities", ignore = true)
    Company toEntity(CompanyCreateDTO dto);

    @Mapping(target = "opportunitiesCount",
             expression = "java(company.getOpportunities() != null ? (long) company.getOpportunities().size() : 0L)")
    CompanyDTO toDTO(Company company);
}
