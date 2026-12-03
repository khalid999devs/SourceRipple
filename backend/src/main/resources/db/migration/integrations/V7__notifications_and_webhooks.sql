CREATE TABLE notifications (
    id                uuid         PRIMARY KEY,
    recipient_user_id uuid         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    project_id        uuid         REFERENCES projects (id) ON DELETE CASCADE,
    kind              varchar(32)  NOT NULL,
    change_event_id   uuid         REFERENCES change_events (id) ON DELETE CASCADE,
    impact_id         uuid         REFERENCES impacts (id) ON DELETE SET NULL,
    message           varchar(500) NOT NULL,
    created_at        timestamptz  NOT NULL,
    read_at           timestamptz
);

CREATE INDEX ix_notifications_recipient_read ON notifications (recipient_user_id, read_at);

CREATE TABLE webhook_endpoints (
    id                   uuid          PRIMARY KEY,
    project_id           uuid          NOT NULL REFERENCES projects (id) ON DELETE CASCADE,
    url                  varchar(2048) NOT NULL,
    encrypted_secret     varchar(200)  NOT NULL,
    event_types          jsonb         NOT NULL,
    enabled              boolean       NOT NULL DEFAULT true,
    consecutive_failures integer       NOT NULL DEFAULT 0,
    created_at           timestamptz   NOT NULL
);

CREATE INDEX ix_webhook_endpoints_project ON webhook_endpoints (project_id);

CREATE TABLE webhook_deliveries (
    id                 uuid         PRIMARY KEY,
    endpoint_id        uuid         NOT NULL REFERENCES webhook_endpoints (id) ON DELETE CASCADE,
    change_event_id    uuid         REFERENCES change_events (id) ON DELETE CASCADE,
    event_id           varchar(40)  NOT NULL,
    event_type         varchar(32)  NOT NULL,
    payload            jsonb        NOT NULL,
    state              varchar(16)  NOT NULL,
    attempt_count      integer      NOT NULL DEFAULT 0,
    next_attempt_at    timestamptz,
    last_response_code integer,
    last_error         varchar(200),
    delivered_at       timestamptz,
    created_at         timestamptz  NOT NULL,
    CONSTRAINT uq_webhook_deliveries_event_id UNIQUE (event_id),
    CONSTRAINT uq_webhook_deliveries_endpoint_change_type UNIQUE (endpoint_id, change_event_id, event_type)
);

CREATE INDEX ix_webhook_deliveries_due ON webhook_deliveries (state, next_attempt_at);
CREATE INDEX ix_webhook_deliveries_endpoint ON webhook_deliveries (endpoint_id, created_at DESC);
