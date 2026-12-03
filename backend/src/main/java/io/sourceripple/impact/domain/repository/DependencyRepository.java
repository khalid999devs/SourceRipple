package io.sourceripple.impact.domain.repository;

import io.sourceripple.impact.domain.model.Dependency;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DependencyRepository extends JpaRepository<Dependency, UUID> {}
