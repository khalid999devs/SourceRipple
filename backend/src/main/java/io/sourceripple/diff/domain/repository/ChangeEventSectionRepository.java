package io.sourceripple.diff.domain.repository;

import io.sourceripple.diff.domain.model.ChangeEventSection;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChangeEventSectionRepository extends JpaRepository<ChangeEventSection, UUID> {}
