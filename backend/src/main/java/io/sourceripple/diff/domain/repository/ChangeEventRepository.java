package io.sourceripple.diff.domain.repository;

import io.sourceripple.diff.domain.model.ChangeEvent;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChangeEventRepository extends JpaRepository<ChangeEvent, UUID> {

    boolean existsByFingerprint(String fingerprint);
}
