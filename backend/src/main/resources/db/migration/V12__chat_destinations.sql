-- Slack and Discord incoming webhooks are webhook endpoints of another kind, so their messages use the same
-- outbox, retries and failure limit. Their URL works as a password, so it is stored encrypted and the url
-- column keeps only a shortened form to show in the app.
ALTER TABLE webhook_endpoints
    ADD COLUMN kind varchar(16) NOT NULL DEFAULT 'WEBHOOK',
    ADD COLUMN encrypted_url text;

ALTER TABLE webhook_endpoints
    ADD CONSTRAINT ck_webhook_endpoints_kind CHECK (kind IN ('WEBHOOK', 'SLACK', 'DISCORD')),
    ADD CONSTRAINT ck_webhook_endpoints_chat_url CHECK (kind = 'WEBHOOK' OR encrypted_url IS NOT NULL);
