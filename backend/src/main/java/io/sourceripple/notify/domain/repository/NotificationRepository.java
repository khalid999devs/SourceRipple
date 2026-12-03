package io.sourceripple.notify.domain.repository;

import io.sourceripple.notify.domain.model.Notification;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {

    @Query("""
            select n from Notification n where n.recipientUserId = :userId
            order by case when n.readAt is null then 0 else 1 end, n.createdAt desc, n.id
            """)
    List<Notification> findForRecipient(UUID userId, Pageable pageable);

    long countByRecipientUserIdAndReadAtIsNull(UUID userId);

    Optional<Notification> findByIdAndRecipientUserId(UUID id, UUID userId);

    @Modifying
    @Query("update Notification n set n.readAt = :now where n.recipientUserId = :userId and n.readAt is null")
    int markAllRead(UUID userId, Instant now);
}
