package io.sourceripple.admin.application;

import io.sourceripple.shared.api.ErrorCode;
import io.sourceripple.shared.api.PageResponse;
import io.sourceripple.shared.api.error.status.BadRequestException;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Read-only views across every organization for the admin console. Plain SQL keeps these
 * instance-wide reads out of the tenant-scoped services, which always check membership.
 */
@Service
@PreAuthorize("hasRole('ADMIN')")
@Transactional(readOnly = true)
public class AdminMonitoringService {

    private static final Set<String> OUTCOMES = Set.of("BASELINE", "UNCHANGED", "NOT_MODIFIED", "CHANGED",
            "FAILED_RETRYABLE", "FAILED_PERMANENT", "BLOCKED");
    private static final Set<String> TRIGGERS = Set.of("BASELINE", "SCHEDULED", "MANUAL", "TICK");

    private final JdbcTemplate jdbc;
    private final Clock clock;

    public AdminMonitoringService(JdbcTemplate jdbc, Clock clock) {
        this.jdbc = jdbc;
        this.clock = clock;
    }

    public PageResponse<Run> runs(String outcome, String trigger, UUID sourceId, int page, int size) {
        StringBuilder where = new StringBuilder(" where 1 = 1");
        List<Object> args = new ArrayList<>();
        if (outcome != null && !outcome.isBlank()) {
            where.append(" and r.outcome = ?");
            args.add(allowed(outcome, OUTCOMES));
        }
        if (trigger != null && !trigger.isBlank()) {
            where.append(" and r.trigger = ?");
            args.add(allowed(trigger, TRIGGERS));
        }
        if (sourceId != null) {
            where.append(" and r.source_id = ?");
            args.add(sourceId);
        }
        return page("""
                select r.id, r.source_id, s.canonical_url, o.name, r.trigger, r.outcome, r.http_status, r.error_code,
                       r.duration_ms, r.bytes, r.started_at, r.finished_at
                from monitor_runs r join sources s on s.id = r.source_id join organizations o on o.id = s.organization_id
                """ + where + " order by r.started_at desc, r.id",
                "select count(*) from monitor_runs r" + where, args, page, size, AdminMonitoringService::run);
    }

    /** {@code status=FAILING} lists sources whose last checks failed; any other value filters on the column. */
    public PageResponse<SourceRow> sources(String status, int page, int size) {
        String where;
        List<Object> args = new ArrayList<>();
        if (status == null || status.isBlank()) {
            where = "";
        } else if ("FAILING".equalsIgnoreCase(status)) {
            where = " where s.consecutive_failures > 0";
        } else {
            where = " where s.status = ?";
            args.add(allowed(status, Set.of("ACTIVE", "INACTIVE")));
        }
        return page("""
                select s.id, s.canonical_url, o.name, s.status, s.consecutive_failures, s.last_error_code,
                       s.last_checked_at, s.last_success_at, s.next_check_at,
                       (select count(*) from watches w where w.source_id = s.id) as watch_count
                from sources s join organizations o on o.id = s.organization_id
                """ + where + " order by s.consecutive_failures desc, s.canonical_url",
                "select count(*) from sources s" + where, args, page, size, AdminMonitoringService::source);
    }

    public Stats stats() {
        Instant since = clock.instant().minus(Duration.ofHours(24));
        return jdbc.queryForObject("""
                select (select count(*) from users) as users,
                       (select count(*) from organizations) as organizations,
                       (select count(*) from watches where status = 'ACTIVE') as active_watches,
                       (select count(*) from monitor_runs where started_at >= ?) as checks_24h,
                       (select count(*) from change_events) as changes,
                       (select count(*) from impacts) as impacts,
                       (select count(*) from webhook_deliveries where state = 'DELIVERED') as delivered,
                       (select count(*) from webhook_deliveries where state = 'FAILED') as failed
                """, (rs, row) -> {
                    long delivered = rs.getLong("delivered");
                    long finished = delivered + rs.getLong("failed");
                    return new Stats(rs.getLong("users"), rs.getLong("organizations"), rs.getLong("active_watches"),
                            rs.getLong("checks_24h"), rs.getLong("changes"), rs.getLong("impacts"),
                            finished == 0 ? null : Math.round(delivered * 1000.0 / finished) / 10.0);
                }, Timestamp.from(since));
    }

    private <T> PageResponse<T> page(String select, String count, List<Object> args, int page, int size,
            RowMapper<T> mapper) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.clamp(size, 1, PageResponse.MAX_SIZE);
        long total = jdbc.queryForObject(count, Long.class, args.toArray());
        List<Object> pageArgs = new ArrayList<>(args);
        pageArgs.add(safeSize);
        pageArgs.add((long) safePage * safeSize);
        List<T> items = jdbc.query(select + " limit ? offset ?", mapper, pageArgs.toArray());
        return new PageResponse<>(items, safePage, safeSize, total, (int) ((total + safeSize - 1) / safeSize));
    }

    private static String allowed(String value, Set<String> allowed) {
        String upper = value.strip().toUpperCase(Locale.ROOT);
        if (!allowed.contains(upper)) {
            throw new BadRequestException(ErrorCode.VALIDATION_FAILED, "Unknown filter value: " + value.strip());
        }
        return upper;
    }

    private static Run run(ResultSet rs, int row) throws SQLException {
        return new Run(rs.getObject("id", UUID.class), rs.getObject("source_id", UUID.class),
                rs.getString("canonical_url"), rs.getString("name"), rs.getString("trigger"), rs.getString("outcome"),
                (Integer) rs.getObject("http_status"), rs.getString("error_code"), (Long) rs.getObject("duration_ms"),
                (Long) rs.getObject("bytes"), instant(rs, "started_at"), instant(rs, "finished_at"));
    }

    private static SourceRow source(ResultSet rs, int row) throws SQLException {
        return new SourceRow(rs.getObject("id", UUID.class), rs.getString("canonical_url"), rs.getString("name"),
                rs.getString("status"), rs.getInt("consecutive_failures"), rs.getString("last_error_code"),
                instant(rs, "last_checked_at"), instant(rs, "last_success_at"), instant(rs, "next_check_at"),
                rs.getLong("watch_count"));
    }

    private static Instant instant(ResultSet rs, String column) throws SQLException {
        Timestamp value = rs.getTimestamp(column);
        return value == null ? null : value.toInstant();
    }

    public record Run(UUID id, UUID sourceId, String url, String organization, String trigger, String outcome,
            Integer httpStatus, String errorCode, Long durationMs, Long bytes, Instant startedAt, Instant finishedAt) {}

    public record SourceRow(UUID id, String url, String organization, String status, int consecutiveFailures,
            String lastErrorCode, Instant lastCheckedAt, Instant lastSuccessAt, Instant nextCheckAt, long watchCount) {}

    /** {@code webhookSuccessRate} is a percentage of finished deliveries, or null before any finish. */
    public record Stats(long users, long organizations, long activeWatches, long checksLast24h, long changes,
            long impacts, Double webhookSuccessRate) {}
}
