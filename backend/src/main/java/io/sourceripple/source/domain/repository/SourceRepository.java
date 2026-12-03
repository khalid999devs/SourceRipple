package io.sourceripple.source.domain.repository;

import io.sourceripple.source.domain.model.Source;
import io.sourceripple.source.domain.model.SourceStatus;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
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

    long countByLastErrorCodeIsNotNull();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Source s where s.id = :sourceId")
    Optional<Source> findByIdForUpdate(UUID sourceId);

    @Query(value = """
            select s.* from sources s
            where s.status = 'ACTIVE' and s.next_check_at <= :now
              and (s.claimed_until is null or s.claimed_until <= :now)
            order by s.next_check_at, s.id
            limit :batch
            for update skip locked
            """, nativeQuery = true)
    List<Source> lockDue(Instant now, int batch);

    @Query(value = """
            select count(*) from sources
            where status = 'ACTIVE' and next_check_at <= :now
              and (claimed_until is null or claimed_until <= :now)
            """, nativeQuery = true)
    long countDue(Instant now);
}
