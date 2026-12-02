package io.sourceripple.source.domain.repository;

import io.sourceripple.source.domain.model.Watch;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WatchRepository extends JpaRepository<Watch, UUID> {

    boolean existsByProjectIdAndSourceId(UUID projectId, UUID sourceId);
}
