package io.sourceripple.repository;

import io.sourceripple.entity.SourceSection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SourceSectionRepository extends JpaRepository<SourceSection, UUID> {

    List<SourceSection> findByVersionIdOrderByPosition(UUID versionId);

    boolean existsByVersionIdAndStableKey(UUID versionId, String stableKey);
}
