package tn.esprit.espritconnect.opportunities.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import tn.esprit.espritconnect.opportunities.dto.response.BookmarkDTO;

public interface BookmarkService {
    BookmarkDTO add(Long opportunityId, Long userId);
    void remove(Long opportunityId, Long userId);
    Page<BookmarkDTO> getMyBookmarks(Long userId, Pageable pageable);
}
