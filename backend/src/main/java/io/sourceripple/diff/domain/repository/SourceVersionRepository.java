package io.sourceripple.diff.domain.repository;

import io.sourceripple.diff.domain.model.SourceVersion;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface SourceVersionRepository extends JpaRepository<SourceVersion, UUID> {

    Optional<SourceVersion> findFirstBySourceIdOrderByFetchedAtDescIdDesc(UUID sourceId);

    boolean existsBySourceId(UUID sourceId);

    @Query("""
            select v.id as versionId, v.fetchedAt as fetchedAt, v.title as title,
                   v.contentSha256 as contentSha256, v.byteCount as byteCount, v.httpStatus as httpStatus
            from SourceVersion v
            where v.source.id = :sourceId
            order by v.fetchedAt desc, v.id desc
            """)
    Page<VersionSummary> summarizeBySourceId(UUID sourceId, Pageable pageable);

    @Query("""
            select v.id from SourceVersion v
            where v.source.id = :sourceId
            order by v.fetchedAt desc, v.id desc limit 1
            """)
    Optional<UUID> findLatestId(UUID sourceId);

    @Modifying(flushAutomatically = true)
    @Query(value = """
            delete from source_versions
            where id in (
                select id from source_versions where source_id = :sourceId
                order by fetched_at desc, id desc offset :retained
            )
            """, nativeQuery = true)
    void pruneOlderVersions(UUID sourceId, int retained);

    interface VersionSummary {
        UUID getVersionId();
        Instant getFetchedAt();
        String getTitle();
        String getContentSha256();
        long getByteCount();
        int getHttpStatus();
    }
}
