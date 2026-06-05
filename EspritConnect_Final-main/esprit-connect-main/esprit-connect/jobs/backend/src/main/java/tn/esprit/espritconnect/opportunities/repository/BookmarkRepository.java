package tn.esprit.espritconnect.opportunities.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.espritconnect.opportunities.entity.Bookmark;

public interface BookmarkRepository extends JpaRepository<Bookmark, Long> {

    Page<Bookmark> findByUserId(Long userId, Pageable pageable);

    boolean existsByUserIdAndOpportunityId(Long userId, Long opportunityId);

    void deleteByUserIdAndOpportunityId(Long userId, Long opportunityId);
}
