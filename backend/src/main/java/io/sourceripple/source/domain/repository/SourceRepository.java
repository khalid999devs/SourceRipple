package io.sourceripple.source.domain.repository;

import io.sourceripple.source.domain.model.Source;
import io.sourceripple.source.domain.model.SourceStatus;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface SourceRepository extends JpaRepository<Source, UUID> {

    Optional<Source> findByOrganizationIdAndCanonicalUrl(UUID organizationId, String canonicalUrl);

    @Query("select s.id from Source s where s.organization.id = :organizationId and s.canonicalUrl = :url")
    Optional<UUID> findIdByOrganizationAndCanonicalUrl(UUID organizationId, String url);

    long countByStatus(SourceStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Source s where s.id = :sourceId")
    Optional<Source> findByIdForUpdate(UUID sourceId);
}
