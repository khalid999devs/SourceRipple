package io.sourceripple.service.monitor;

import io.sourceripple.config.SourceRippleProperties;
import io.sourceripple.service.change.ChangeDetectionService;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RetentionService {

    private final ChangeDetectionService changes;
    private final int retained;

    public RetentionService(ChangeDetectionService changes, SourceRippleProperties properties) {
        this.changes = changes;
        this.retained = Math.max(1, properties.watches().versionsRetained());
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void prune(UUID sourceId) {
        changes.prune(sourceId, retained);
    }
}
