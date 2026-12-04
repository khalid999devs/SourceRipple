package io.sourceripple.source.application.watch.policy;

import io.sourceripple.shared.api.ErrorCode;
import io.sourceripple.shared.api.error.status.ConflictException;
import io.sourceripple.shared.infrastructure.config.SourceRippleProperties;
import io.sourceripple.source.domain.model.SourceStatus;
import io.sourceripple.source.domain.repository.SourceRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
public class SourceCapacity {

    private static final long CAPACITY_LOCK = 801902014;

    private final JdbcTemplate jdbc;
    private final SourceRepository sources;
    private final int maxActiveSources;

    public SourceCapacity(JdbcTemplate jdbc, SourceRepository sources, SourceRippleProperties properties) {
        this.jdbc = jdbc;
        this.sources = sources;
        this.maxActiveSources = properties.watches().maxActiveSources();
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void lock() {
        jdbc.queryForObject("select 1 from pg_advisory_xact_lock(?)", Integer.class, CAPACITY_LOCK);
    }

    public void requireSlot() {
        if (!hasSlot()) {
            throw new ConflictException(ErrorCode.QUOTA_EXCEEDED, "The active source limit has been reached.");
        }
    }

    public boolean hasSlot() {
        return sources.countByStatus(SourceStatus.ACTIVE) < maxActiveSources;
    }
}
