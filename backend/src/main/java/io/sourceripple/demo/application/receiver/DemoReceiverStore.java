package io.sourceripple.demo.application.receiver;

import io.sourceripple.demo.application.receiver.DemoSignatureVerifier.Result;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

@Service
@ConditionalOnProperty(name = "sourceripple.demo.enabled", havingValue = "true")
public class DemoReceiverStore {

    private static final String EVENTS_KEY = "demo.receiver.events";
    private static final TypeReference<List<Event>> EVENT_LIST = new TypeReference<>() {};

    private final JdbcTemplate jdbc;
    private final JsonMapper json;
    private final Clock clock;

    public DemoReceiverStore(JdbcTemplate jdbc, JsonMapper json, Clock clock) {
        this.jdbc = jdbc;
        this.json = json;
        this.clock = clock;
    }

    @Transactional
    public void record(String eventId, Result result) {
        jdbc.update("insert into app_settings (key, value) values (?, '[]'::jsonb) on conflict (key) do nothing",
                EVENTS_KEY);
        String stored = jdbc.queryForObject("select value::text from app_settings where key = ? for update",
                String.class, EVENTS_KEY);
        List<Event> events = new ArrayList<>(json.readValue(stored, EVENT_LIST));
        boolean valid = result == Result.VALID;
        Event existing = events.stream().filter(event -> event.eventId().equals(eventId)).findFirst().orElse(null);
        if (existing != null && (existing.signatureValid() || !valid)) {
            return;
        }
        events.removeIf(event -> event.eventId().equals(eventId));
        events.addFirst(new Event(eventId, clock.instant(), valid, result));
        jdbc.update("update app_settings set value = cast(? as jsonb) where key = ?",
                json.writeValueAsString(events.subList(0, Math.min(events.size(), 50))), EVENTS_KEY);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public List<Event> list() {
        return jdbc.query("select value::text from app_settings where key = ?",
                (row, ignored) -> json.readValue(row.getString(1), EVENT_LIST), EVENTS_KEY)
                .stream().findFirst().orElseGet(List::of);
    }

    public record Event(String eventId, Instant receivedAt, boolean signatureValid, Result verification) {}
}
