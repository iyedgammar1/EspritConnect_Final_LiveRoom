package tn.esprit.espritconnect.opportunities.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import tn.esprit.espritconnect.opportunities.dto.response.ApplicationDTO;
import tn.esprit.espritconnect.opportunities.entity.Application;

@Mapper(componentModel = "spring")
public interface ApplicationMapper {

    @Mapping(target = "opportunityId",    source = "opportunity.id")
    @Mapping(target = "opportunityTitle", source = "opportunity.title")
    @Mapping(target = "candidateId",      source = "candidate.id")
    @Mapping(target = "candidateName",    expression = "java(app.getCandidate().getFullName() != null ? app.getCandidate().getFullName() : app.getCandidate().getEmail())")
    ApplicationDTO toDTO(Application app);
}
