package tn.esprit.espritconnect.opportunities.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.espritconnect.auth.entity.User;
import tn.esprit.espritconnect.auth.repository.UserRepository;
import tn.esprit.espritconnect.opportunities.dto.response.BookmarkDTO;
import tn.esprit.espritconnect.opportunities.entity.Bookmark;
import tn.esprit.espritconnect.opportunities.entity.Opportunity;
import tn.esprit.espritconnect.opportunities.exception.OpportunityNotFoundException;
import tn.esprit.espritconnect.opportunities.mapper.BookmarkMapper;
import tn.esprit.espritconnect.opportunities.repository.BookmarkRepository;
import tn.esprit.espritconnect.opportunities.repository.OpportunityRepository;
import tn.esprit.espritconnect.opportunities.service.BookmarkService;

@Service
@RequiredArgsConstructor
@Transactional
public class BookmarkServiceImpl implements BookmarkService {

    private final BookmarkRepository    bookmarkRepository;
    private final OpportunityRepository opportunityRepository;
    private final UserRepository        userRepository;
    private final BookmarkMapper        mapper;

    @Override
    public BookmarkDTO add(Long opportunityId, Long userId) {
        if (bookmarkRepository.existsByUserIdAndOpportunityId(userId, opportunityId)) {
            throw new IllegalStateException("Cette offre est déjà dans vos favoris");
        }
        Opportunity opp = opportunityRepository.findById(opportunityId)
            .orElseThrow(() -> new OpportunityNotFoundException(opportunityId));
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new IllegalArgumentException("User introuvable : " + userId));

        Bookmark bookmark = Bookmark.builder()
            .user(user)
            .opportunity(opp)
            .build();
        return mapper.toDTO(bookmarkRepository.save(bookmark));
    }

    @Override
    public void remove(Long opportunityId, Long userId) {
        bookmarkRepository.deleteByUserIdAndOpportunityId(userId, opportunityId);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<BookmarkDTO> getMyBookmarks(Long userId, Pageable pageable) {
        return bookmarkRepository.findByUserId(userId, pageable).map(mapper::toDTO);
    }
}
