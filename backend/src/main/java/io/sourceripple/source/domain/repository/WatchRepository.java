package io.sourceripple.source.domain.repository;

import io.sourceripple.source.domain.model.Watch;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface WatchRepository extends JpaRepository<Watch, UUID> {

    boolean existsByProjectIdAndSourceId(UUID projectId, UUID sourceId);

    @EntityGraph(attributePaths = "source")
    Page<Watch> findByProjectId(UUID projectId, Pageable pageable);

    @Query("select w.project.organization.id from Watch w where w.id = :watchId")
    Optional<UUID> findOrganizationIdById(UUID watchId);

    @Query("""
            select count(w) as watchCount,
                   count(case when s.lastErrorCode is not null then 1 else null end) as failingSources,
                   max(s.lastCheckedAt) as lastCheckAt
            from Watch w join w.source s
            where w.project.id = :projectId
            """)
    ProjectWatchSummary summarize(UUID projectId);

    interface ProjectWatchSummary {
        long getWatchCount();
        long getFailingSources();
        Instant getLastCheckAt();
    }
}
