package io.sourceripple.impact.domain.repository;

import io.sourceripple.impact.domain.model.Dependency;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface DependencyRepository extends JpaRepository<Dependency, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from Dependency d where d.id = :dependencyId")
    Optional<Dependency> findByIdForUpdate(UUID dependencyId);

    @Query("select d.watch.project.organization.id from Dependency d where d.id = :dependencyId")
    Optional<UUID> findOrganizationIdById(UUID dependencyId);

    Page<Dependency> findByWatchProjectId(UUID projectId, Pageable pageable);

    @Query("""
            select count(d) > 0 from Dependency d
            where d.watch.id = :watchId and d.externalId = :externalId
              and coalesce(d.sectionKey, '') = coalesce(:sectionKey, '')
              and (:excludedId is null or d.id <> :excludedId)
            """)
    boolean duplicate(UUID watchId, String sectionKey, String externalId, UUID excludedId);
}
