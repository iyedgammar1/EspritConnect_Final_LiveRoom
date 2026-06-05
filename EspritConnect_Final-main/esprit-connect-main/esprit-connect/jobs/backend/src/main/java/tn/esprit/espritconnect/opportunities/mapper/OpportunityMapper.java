package tn.esprit.espritconnect.opportunities.mapper;

import org.mapstruct.*;
import tn.esprit.espritconnect.opportunities.dto.request.OpportunityCreateDTO;
import tn.esprit.espritconnect.opportunities.dto.request.OpportunityUpdateDTO;
import tn.esprit.espritconnect.opportunities.dto.response.OpportunityDetailDTO;
import tn.esprit.espritconnect.opportunities.dto.response.OpportunityListDTO;
import tn.esprit.espritconnect.opportunities.entity.Opportunity;

@Mapper(componentModel = "spring",
        uses = {CompanyMapper.class, CategoryMapper.class},
        nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface OpportunityMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "company", ignore = true)
    @Mapping(target = "category", ignore = true)
    @Mapping(target = "postedBy", ignore = true)
    @Mapping(target = "applications", ignore = true)
    @Mapping(target = "bookmarks", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "postedAt", ignore = true)
    Opportunity toEntity(OpportunityCreateDTO dto);

    @Mapping(target = "companyName",     source = "company.name")
    @Mapping(target = "companyLogoUrl",  source = "company.logoUrl")
    @Mapping(target = "companyVerified", source = "company.verified")
    @Mapping(target = "categoryName",    source = "category.name")
    @Mapping(target = "applicationsCount", expression = "java((long) opp.getApplications().size())")
    OpportunityListDTO toListDTO(Opportunity opp);

    @Mapping(target = "company",       source = "company")
    @Mapping(target = "category",      source = "category")
    @Mapping(target = "postedById",    source = "postedBy.id")
    @Mapping(target = "postedByName",  expression = "java(opp.getPostedBy().getFullName() != null ? opp.getPostedBy().getFullName() : opp.getPostedBy().getEmail())")
    @Mapping(target = "applicationsCount", expression = "java((long) opp.getApplications().size())")
    @Mapping(target = "alreadyApplied",  ignore = true)
    @Mapping(target = "bookmarked",      ignore = true)
    OpportunityDetailDTO toDetailDTO(Opportunity opp);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "postedBy", ignore = true)
    @Mapping(target = "applications", ignore = true)
    @Mapping(target = "bookmarks", ignore = true)
    @Mapping(target = "postedAt", ignore = true)
    @Mapping(target = "company", ignore = true)
    @Mapping(target = "category", ignore = true)
    void updateEntityFromDto(OpportunityUpdateDTO dto, @MappingTarget Opportunity entity);
}
