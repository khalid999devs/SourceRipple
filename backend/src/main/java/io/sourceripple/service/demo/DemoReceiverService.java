package io.sourceripple.service.demo;

import io.sourceripple.config.SourceRippleProperties;
import io.sourceripple.dto.demo.DemoReceiverEvent;
import io.sourceripple.dto.demo.SignatureResult;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Clock;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

// Plays the customer side of a webhook in the demo. It checks the signature and keeps the last 50 events.
@Service
@ConditionalOnProperty(name = "sourceripple.demo.enabled", havingValue = "true")
public class DemoReceiverService {

    private static final String EVENTS_KEY = "demo.receiver.events";
    private static final TypeReference<List<DemoReceiverEvent>> EVENT_LIST = new TypeReference<>() {};
    private static final int MAX_EVENTS = 50;

    private static final String ALGORITHM = "HmacSHA256";
    private static final long WINDOW_SECONDS = 300;

    private final JdbcTemplate jdbc;
    private final JsonMapper json;
    private final Clock clock;
    private final byte[] secret;

    public DemoReceiverService(JdbcTemplate jdbc, JsonMapper json, Clock clock, SourceRippleProperties properties) {
        this.jdbc = jdbc;
        this.json = json;
        this.clock = clock;

        String configured = properties.demo().webhookSecret();
        this.secret = configured == null || configured.isBlank()
                ? new byte[0]
                : configured.getBytes(StandardCharsets.UTF_8);
    }

    public SignatureResult verify(String timestamp, String signature, byte[] body) {
        if (secret.length == 0) {
            return SignatureResult.SECRET_UNAVAILABLE;
        }
        if (timestamp == null || !timestamp.matches("[0-9]{1,12}")) {
            return SignatureResult.INVALID_TIMESTAMP;
        }

        long signedAt = Long.parseLong(timestamp);
        long now = clock.instant().getEpochSecond();
        if (signedAt < now - WINDOW_SECONDS || signedAt > now + WINDOW_SECONDS) {
            return SignatureResult.TIMESTAMP_OUTSIDE_WINDOW;
        }
        if (signature == null || !signature.matches("v1=[0-9a-fA-F]{64}")) {
            return SignatureResult.INVALID_SIGNATURE;
        }

        byte[] supplied = HexFormat.of().parseHex(signature.substring(3));
        boolean matches = MessageDigest.isEqual(sign(timestamp, body), supplied);
        return matches ? SignatureResult.VALID : SignatureResult.INVALID_SIGNATURE;
    }

    // A valid event is never replaced by a later invalid copy with the same id.
    @Transactional
    public void record(String eventId, SignatureResult result) {
        jdbc.update("insert into app_settings (key, value) values (?, '[]'::jsonb) on conflict (key) do nothing",
                EVENTS_KEY);
        String stored = jdbc.queryForObject("select value::text from app_settings where key = ? for update",
                String.class, EVENTS_KEY);

        List<DemoReceiverEvent> events = new ArrayList<>(json.readValue(stored, EVENT_LIST));
        boolean valid = result == SignatureResult.VALID;

        DemoReceiverEvent existing = events.stream()
                .filter(event -> event.eventId().equals(eventId))
                .findFirst()
                .orElse(null);
        if (existing != null && (existing.signatureValid() || !valid)) {
            return;
        }

        events.removeIf(event -> event.eventId().equals(eventId));
        events.addFirst(new DemoReceiverEvent(eventId, clock.instant(), valid, result));

        List<DemoReceiverEvent> newest = events.subList(0, Math.min(events.size(), MAX_EVENTS));
        jdbc.update("update app_settings set value = cast(? as jsonb) where key = ?",
                json.writeValueAsString(newest), EVENTS_KEY);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public List<DemoReceiverEvent> list() {
        return jdbc.query("select value::text from app_settings where key = ?",
                        (row, rowNumber) -> json.readValue(row.getString(1), EVENT_LIST), EVENTS_KEY)
                .stream()
                .findFirst()
                .orElseGet(List::of);
    }

    private byte[] sign(String timestamp, byte[] body) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(new SecretKeySpec(secret, ALGORITHM));
            mac.update(timestamp.getBytes(StandardCharsets.US_ASCII));
            mac.update((byte) '.');
            return mac.doFinal(body);
        } catch (GeneralSecurityException failure) {
            throw new IllegalStateException("Demo signature verification is unavailable.", failure);
        }
    }
}
