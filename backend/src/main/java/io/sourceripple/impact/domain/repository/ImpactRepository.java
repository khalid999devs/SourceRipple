package io.sourceripple.impact.domain.repository;

import io.sourceripple.impact.domain.model.Impact;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ImpactRepository extends JpaRepository<Impact, UUID> {}
