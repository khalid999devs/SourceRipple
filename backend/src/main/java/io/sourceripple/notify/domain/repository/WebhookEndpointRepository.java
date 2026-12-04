package io.sourceripple.notify.domain.repository;

import io.sourceripple.notify.domain.model.WebhookEndpoint;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface WebhookEndpointRepository extends JpaRepository<WebhookEndpoint, UUID> {

    List<WebhookEndpoint> findByProjectIdAndEnabledTrue(UUID projectId);

    List<WebhookEndpoint> findByProjectIdOrderByCreatedAtAsc(UUID projectId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from WebhookEndpoint e where e.id = :id")
    Optional<WebhookEndpoint> findByIdForUpdate(UUID id);

    @Query("select e.project.organization.id from WebhookEndpoint e where e.id = :id")
    Optional<UUID> findOrganizationIdById(UUID id);

    @Query("select e.project.id from WebhookEndpoint e where e.id = :id")
    Optional<UUID> findProjectIdById(UUID id);
}
