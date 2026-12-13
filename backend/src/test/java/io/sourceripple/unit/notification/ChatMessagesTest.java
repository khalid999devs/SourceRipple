package io.sourceripple.unit.notification;

import static org.assertj.core.api.Assertions.assertThat;

import io.sourceripple.service.notification.ChangeNotification.Change;
import io.sourceripple.service.notification.ChangeNotification.Target;
import io.sourceripple.service.notification.ChatMessages;
import io.sourceripple.service.notification.ImpactNotification;
import io.sourceripple.service.notification.NotificationChannel;
import io.sourceripple.service.notification.SourceChangeNotification;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class ChatMessagesTest {

    private static final String LINK = "https://ripple.example/app/changes/c1?project=p1";
    private static final NotificationChannel UNUSED = notification -> {};

    @Test
    void aSlackMessageNamesTheSourceTheServicesAndLinksToTheChange() {
        Map<String, Object> body = ChatMessages.slack(impacts(
                item("billing-api", "payments/parameters", "MATCHED"),
                item("checkout", null, "UNCERTAIN")), LINK);

        assertThat(body).containsEntry("text", "2 new impacts in Payments from docs.vendor.example/payments")
                .containsEntry("unfurl_links", false);
        assertThat(slackText(body)).isEqualTo("""
                *2 new impacts in Payments from docs.vendor.example/payments*
                • billing-api · payments/parameters · matched
                • checkout · whole page · uncertain
                <https://ripple.example/app/changes/c1?project=p1|Open the change>""");
    }

    @Test
    void slackTextFromAPageCannotMentionOrLink() {
        Map<String, Object> body = ChatMessages.slack(
                sourceChange("<!everyone> & <@U123> <https://evil.example|click>"), LINK);

        assertThat(slackText(body))
                .contains("• &lt;!everyone&gt; &amp; &lt;@U123&gt; &lt;https://evil.example|click&gt;")
                .doesNotContain("<!everyone>", "<@U123>", "<https://evil.example");
    }

    @Test
    void aDiscordMessageAllowsNoMentionsAndEscapesMarkdown() {
        Map<String, Object> body = ChatMessages.discord(
                sourceChange("@everyone [click](https://evil.example) **now**"), LINK);
        String content = (String) body.get("content");

        assertThat(body).containsEntry("allowed_mentions", Map.of("parse", List.of())).containsEntry("flags", 4);
        assertThat(content).doesNotContain("@everyone", "[click](https://evil.example)", "**now**");
        assertThat(content).contains("@​everyone", "\\[click\\]\\(https\\://evil.example\\)", "\\*\\*now\\*\\*");
        assertThat(content).endsWith("[Open the change](<" + LINK + ">)");
    }

    @Test
    void aLongListStopsAtTenLinesAndCountsTheRest() {
        String content = (String) ChatMessages.discord(sourceChange(
                IntStream.rangeClosed(1, 14).mapToObj(i -> "section-" + i).toArray(String[]::new)), LINK)
                .get("content");

        assertThat(content.lines().filter(line -> line.startsWith("• "))).hasSize(10);
        assertThat(content).contains("and 4 more");
    }

    @Test
    void aDiscordMessageStaysUnderTheTwoThousandCharacterLimit() {
        String content = (String) ChatMessages.discord(sourceChange(
                IntStream.rangeClosed(1, 10).mapToObj(i -> "x".repeat(400)).toArray(String[]::new)), LINK)
                .get("content");

        assertThat(content).hasSizeLessThanOrEqualTo(2000).contains("more").endsWith("(<" + LINK + ">)");
    }

    @SuppressWarnings("unchecked")
    private static String slackText(Map<String, Object> body) {
        var block = ((List<Map<String, Object>>) body.get("blocks")).getFirst();
        return (String) ((Map<String, Object>) block.get("text")).get("text");
    }

    private static ImpactNotification impacts(ImpactNotification.Item... items) {
        return new ImpactNotification(UNUSED, change(), target(), List.of(items));
    }

    private static SourceChangeNotification sourceChange(String... sections) {
        return new SourceChangeNotification(UNUSED, change(), target(), UUID.randomUUID(), List.of(sections));
    }

    private static ImpactNotification.Item item(String externalId, String sectionKey, String confidence) {
        return new ImpactNotification.Item(UUID.randomUUID(), externalId, sectionKey, confidence, "NEW");
    }

    private static Change change() {
        return new Change(UUID.randomUUID(), UUID.randomUUID(), Instant.parse("2026-12-13T09:00:00Z"));
    }

    private static Target target() {
        return new Target(UUID.randomUUID(), UUID.randomUUID(), "Payments", "docs.vendor.example/payments");
    }
}
