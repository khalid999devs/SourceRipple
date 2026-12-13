package io.sourceripple.service.notification;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;

// Builds the short message a Slack or Discord channel shows. Section names and titles come from watched pages and
// dependency names from users, so every piece of text is escaped: a page cannot mention @everyone, ping a user or
// hide a link in the channel.
public final class ChatMessages {

    static final int MAX_LINES = 10;
    static final int DISCORD_LIMIT = 2000;
    static final int SLACK_LIMIT = 3000;

    private ChatMessages() {}

    public static Map<String, Object> slack(ChangeNotification notification, String changeUrl) {
        String title = slackEscape(notification.message());
        List<String> lines = bullets(notification.lines(), ChatMessages::slackEscape);
        String link = "<" + changeUrl + "|Open the change>";
        String text = fit("*" + title + "*", lines, notification.lines().size(), link, SLACK_LIMIT);

        Map<String, Object> section = new LinkedHashMap<>();
        section.put("type", "section");
        section.put("text", Map.of("type", "mrkdwn", "text", text));

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("text", title);
        body.put("blocks", List.of(section));
        body.put("unfurl_links", false);
        body.put("unfurl_media", false);
        return body;
    }

    public static Map<String, Object> discord(ChangeNotification notification, String changeUrl) {
        String title = discordEscape(notification.message());
        List<String> lines = bullets(notification.lines(), ChatMessages::discordEscape);
        String link = "[Open the change](<" + changeUrl + ">)";

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("content", fit("**" + title + "**", lines, notification.lines().size(), link, DISCORD_LIMIT));
        // No mention in the message notifies anyone, whatever the text says.
        body.put("allowed_mentions", Map.of("parse", List.of()));
        // Suppresses link previews.
        body.put("flags", 4);
        return body;
    }

    // Slack reads <...> as mentions and links and & as the start of an entity.
    static String slackEscape(String text) {
        return text == null ? "" : text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    // Discord markdown and mentions are turned into plain characters. A zero-width space after @ breaks @everyone
    // and @here even in clients that ignore allowed_mentions.
    static String discordEscape(String text) {
        if (text == null) {
            return "";
        }

        StringBuilder escaped = new StringBuilder(text.length() + 8);

        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if ("\\*_~`|>[]()#-<:".indexOf(c) >= 0) {
                escaped.append('\\');
            }

            escaped.append(c);
            if (c == '@') {
                escaped.append('​');
            }
        }

        return escaped.toString();
    }

    private static List<String> bullets(List<String> items, UnaryOperator<String> escape) {
        return items.stream().limit(MAX_LINES).map(item -> "• " + escape.apply(oneLine(item))).toList();
    }

    private static String oneLine(String text) {
        return text == null ? "" : text.replaceAll("\\s+", " ").strip();
    }

    // Shows as many lines as fit under the limit and says how many were left out.
    private static String fit(String title, List<String> lines, int total, String link, int limit) {
        for (int shown = lines.size(); shown >= 0; shown--) {
            List<String> parts = new ArrayList<>();
            parts.add(title);
            parts.addAll(lines.subList(0, shown));
            if (total > shown) {
                parts.add("and " + (total - shown) + " more");
            }
            parts.add(link);

            String message = String.join("\n", parts);
            if (message.length() <= limit) {
                return message;
            }
        }

        String tail = "\n" + link;
        return title.substring(0, Math.max(0, limit - tail.length() - 1)) + "…" + tail;
    }
}
