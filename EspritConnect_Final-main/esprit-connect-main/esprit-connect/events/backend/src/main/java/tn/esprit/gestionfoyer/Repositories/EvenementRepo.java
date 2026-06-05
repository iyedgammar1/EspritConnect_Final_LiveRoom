package tn.esprit.gestionfoyer.Repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.esprit.gestionfoyer.Entities.Evenement;
import tn.esprit.gestionfoyer.Entities.EventApprovalStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface EvenementRepo extends JpaRepository<Evenement, Long> {
    List<Evenement> findByStartDateAfter(LocalDateTime date);
    List<Evenement> findByNameContainingIgnoreCase(String name);

    @Query("""
            select e from Evenement e
            where e.approvalStatus = :approved or e.approvalStatus is null
            order by e.startDate asc
            """)
    List<Evenement> findApprovedOrLegacy(@Param("approved") EventApprovalStatus approved);

    @Query("""
            select e from Evenement e
            where e.idEvenement = :id
              and (e.approvalStatus = :approved or e.approvalStatus is null)
            """)
    Optional<Evenement> findApprovedOrLegacyById(@Param("id") long id, @Param("approved") EventApprovalStatus approved);

    @Query("""
            select e from Evenement e
            where e.idEvenement = :id
            """)
    Optional<Evenement> findAnyById(@Param("id") long id);

    @Query("""
            select e from Evenement e
            where e.startDate > :date
              and (e.approvalStatus = :approved or e.approvalStatus is null)
            order by e.startDate asc
            """)
    List<Evenement> findUpcomingApprovedOrLegacy(
            @Param("date") LocalDateTime date,
            @Param("approved") EventApprovalStatus approved
    );

    List<Evenement> findByApprovalStatusOrderBySubmittedAtDescStartDateAsc(EventApprovalStatus status);

    @Query("""
            select e from Evenement e
            where e.approvalStatus = :status
              and ((:userId is not null and e.creatorUserId = :userId)
                   or (:email is not null and lower(e.creatorEmail) = lower(:email)))
            order by e.submittedAt desc, e.startDate asc
            """)
    List<Evenement> findPendingForCreator(
            @Param("status") EventApprovalStatus status,
            @Param("userId") Long userId,
            @Param("email") String email
    );
}
