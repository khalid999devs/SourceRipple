package io.sourceripple.source.domain.repository;

import io.sourceripple.source.domain.model.Source;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SourceRepository extends JpaRepository<Source, UUID> {

    Optional<Source> findByOrganizationIdAndCanonicalUrl(UUID organizationId, String canonicalUrl);
}
