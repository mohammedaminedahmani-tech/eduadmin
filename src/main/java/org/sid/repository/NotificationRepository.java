package org.sid.repository;

import java.util.Optional;

import org.sid.entites.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    @Query("""
            select n from Notification n
            where n.recipient.id = :recipientId and (:unreadOnly = false or n.read = false)
            """)
    Page<Notification> findForUser(Long recipientId, boolean unreadOnly, Pageable pageable);

    long countByRecipientIdAndReadFalse(Long recipientId);

    Optional<Notification> findByIdAndRecipientId(Long id, Long recipientId);

    @Modifying(clearAutomatically = true)
    @Query("update Notification n set n.read = true where n.recipient.id = :recipientId and n.read = false")
    void markAllAsRead(Long recipientId);

    @Modifying
    @Query("delete from Notification n where n.recipient.id = :recipientId")
    void deleteForUser(Long recipientId);
}
