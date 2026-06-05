package tn.esprit.espritconnect.opportunities.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import tn.esprit.espritconnect.opportunities.dto.response.BookmarkDTO;
import tn.esprit.espritconnect.opportunities.entity.Bookmark;

@Mapper(componentModel = "spring")
public interface BookmarkMapper {

    @Mapping(target = "userId",           source = "user.id")
    @Mapping(target = "opportunityId",    source = "opportunity.id")
    @Mapping(target = "opportunityTitle", source = "opportunity.title")
    BookmarkDTO toDTO(Bookmark bookmark);
}
