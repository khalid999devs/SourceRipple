package io.sourceripple.monitor.domain.repository;

import io.sourceripple.monitor.domain.model.MonitorRun;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MonitorRunRepository extends JpaRepository<MonitorRun, UUID> {

    Page<MonitorRun> findBySourceId(UUID sourceId, Pageable pageable);
}
