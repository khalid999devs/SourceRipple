package io.sourceripple.diff.domain.repository;

import io.sourceripple.diff.domain.model.SourceVersion;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SourceVersionRepository extends JpaRepository<SourceVersion, UUID> {

    Optional<SourceVersion> findFirstBySourceIdOrderByFetchedAtDesc(UUID sourceId);
}
