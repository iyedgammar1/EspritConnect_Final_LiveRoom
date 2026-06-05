package tn.esprit.gestionfoyer.Repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.esprit.gestionfoyer.Entities.EventApprovalStatus;
import tn.esprit.gestionfoyer.Entities.EventNotification;
import tn.esprit.gestionfoyer.Entities.EventNotificationType;

import java.util.List;

public interface EventNotificationRepo extends JpaRepository<EventNotification, Long> {

    @Query("""
            select n from EventNotification n
            where (:userId is not null and n.recipientUserId = :userId)
               or (:email is not null and lower(n.recipientEmail) = lower(:email))
            order by n.createdAt desc
            """)
    List<EventNotification> findForRecipient(@Param("userId") Long userId, @Param("email") String email);

    @Query("""
            select count(n) from EventNotification n
            where n.readNotification = false
              and ((:userId is not null and n.recipientUserId = :userId)
                   or (:email is not null and lower(n.recipientEmail) = lower(:email)))
            """)
    long countUnreadForRecipient(@Param("userId") Long userId, @Param("email") String email);

    @Modifying
    @Query("""
            delete from EventNotification n
            where (:userId is not null and n.recipientUserId = :userId)
               or (:email is not null and lower(n.recipientEmail) = lower(:email))
            """)
    int deleteForRecipient(@Param("userId") Long userId, @Param("email") String email);

    void deleteByEventId(Long eventId);

    void deleteByEventIdAndType(Long eventId, EventNotificationType type);

    @Modifying
    @Query("""
            delete from EventNotification n
            where n.type = :type
              and (n.eventId is null or not exists (
                  select e.idEvenement from Evenement e
                  where e.idEvenement = n.eventId
                    and e.approvalStatus = :pending
              ))
            """)
    int deleteStaleSubmissionNotifications(
            @Param("type") EventNotificationType type,
            @Param("pending") EventApprovalStatus pending
    );
}
