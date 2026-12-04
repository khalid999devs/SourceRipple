package io.sourceripple.repository;

import io.sourceripple.entity.MonitorRun;
import io.sourceripple.entity.enums.RunTrigger;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MonitorRunRepository extends JpaRepository<MonitorRun, UUID> {

    Page<MonitorRun> findBySourceId(UUID sourceId, Pageable pageable);

    Optional<MonitorRun> findFirstBySourceIdAndTriggerOrderByStartedAtDesc(UUID sourceId, RunTrigger trigger);

    List<MonitorRun> findTop2BySourceIdAndOutcomeIsNotNullOrderByStartedAtDescIdDesc(UUID sourceId);
}
