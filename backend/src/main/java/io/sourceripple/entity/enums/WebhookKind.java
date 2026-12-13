package io.sourceripple.entity.enums;

// Where an endpoint's messages go. Slack and Discord get a short chat message instead of the signed JSON event.
public enum WebhookKind {
    WEBHOOK,
    SLACK,
    DISCORD;

    public boolean isChat() {
        return this != WEBHOOK;
    }
}
