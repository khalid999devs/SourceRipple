package io.sourceripple.notify.domain.repository;

import io.sourceripple.notify.domain.model.DeliveryState;
import io.sourceripple.notify.domain.model.WebhookDelivery;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface WebhookDeliveryRepository extends JpaRepository<WebhookDelivery, UUID> {

    @Query("select d.id from WebhookDelivery d where d.changeEventId = :changeEventId and d.state = 'QUEUED' order by d.id")
    List<UUID> findQueuedIds(UUID changeEventId);

    @Query("""
            select d.id from WebhookDelivery d
            where d.state in :states and d.nextAttemptAt <= :now
            order by d.nextAttemptAt, d.id
            """)
    List<UUID> findDueIds(Collection<DeliveryState> states, Instant now, Pageable pageable);

    @Query(value = "select * from webhook_deliveries where id = :id for update skip locked", nativeQuery = true)
    Optional<WebhookDelivery> lockById(UUID id);

    Page<WebhookDelivery> findByEndpointIdOrderByCreatedAtDesc(UUID endpointId, Pageable pageable);

    long countByState(DeliveryState state);

    long countByStateIn(Collection<DeliveryState> states);
}
