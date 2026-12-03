package io.sourceripple.notify.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import io.sourceripple.support.AbstractIntegrationTest;
import jakarta.servlet.http.Cookie;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

class NotificationApiIT extends AbstractIntegrationTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void listsUnreadFirstAndMarksReadOneOrAll() throws Exception {
        Cookie user = registerAndLogin("MAINTAINER");
        UUID userId = currentUserId(user);
        UUID older = insert(userId, "Older unread", Instant.parse("2026-11-01T00:00:00Z"), null);
        UUID read = insert(userId, "Already read", Instant.parse("2026-11-03T00:00:00Z"),
                Instant.parse("2026-11-03T01:00:00Z"));
        UUID newer = insert(userId, "Newer unread", Instant.parse("2026-11-02T00:00:00Z"), null);

        mvc.perform(get("/api/v1/notifications").cookie(user))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(2))
                .andExpect(jsonPath("$.items[0].id").value(newer.toString()))
                .andExpect(jsonPath("$.items[1].id").value(older.toString()))
                .andExpect(jsonPath("$.items[2].id").value(read.toString()));

        postJson("/api/v1/notifications/" + newer + "/read", user, "{}").andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/notifications").cookie(user)).andExpect(jsonPath("$.unreadCount").value(1));

        postJson("/api/v1/notifications/read-all", user, "{}").andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/notifications").cookie(user)).andExpect(jsonPath("$.unreadCount").value(0));
    }

    @Test
    void anotherUsersNotificationLooksMissing() throws Exception {
        Cookie owner = registerAndLogin("MAINTAINER");
        UUID theirs = insert(currentUserId(owner), "Private", Instant.now(), null);
        Cookie stranger = registerAndLogin("REVIEWER");

        postJson("/api/v1/notifications/" + theirs + "/read", stranger, "{}").andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/notifications").cookie(stranger))
                .andExpect(jsonPath("$.items.length()").value(0));
    }

    private UUID currentUserId(Cookie session) throws Exception {
        String body = mvc.perform(get("/api/v1/auth/me").cookie(session)).andReturn().getResponse().getContentAsString();
        return UUID.fromString(JsonPath.read(body, "$.user.id"));
    }

    private UUID insert(UUID userId, String message, Instant createdAt, Instant readAt) {
        UUID id = UUID.randomUUID();
        jdbc.update("""
                insert into notifications (id, recipient_user_id, kind, message, created_at, read_at)
                values (?, ?, 'SOURCE_CHANGED', ?, ?, ?)
                """, id, userId, message, Timestamp.from(createdAt),
                readAt == null ? null : Timestamp.from(readAt));
        return id;
    }
}
