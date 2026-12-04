CREATE TABLE sources (
    id                     uuid          PRIMARY KEY,
    organization_id        uuid          NOT NULL REFERENCES organizations (id) ON DELETE CASCADE,
    canonical_url          varchar(2048) NOT NULL,
    kind                   varchar(10)   NOT NULL,
    status                 varchar(20)   NOT NULL,
    etag                   text,
    last_modified          text,
    check_interval_seconds bigint,
    next_check_at          timestamptz,
    claimed_until          timestamptz,
    last_checked_at        timestamptz,
    last_success_at        timestamptz,
    consecutive_failures   integer       NOT NULL DEFAULT 0,
    last_error_code        varchar(64),
    CONSTRAINT uq_sources_organization_url UNIQUE (organization_id, canonical_url),
    CONSTRAINT ck_sources_kind CHECK (kind IN ('HTML', 'RSS')),
    CONSTRAINT ck_sources_status CHECK (status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT ck_sources_interval CHECK (check_interval_seconds IS NULL OR check_interval_seconds > 0),
    CONSTRAINT ck_sources_failures CHECK (consecutive_failures >= 0)
);

CREATE INDEX ix_sources_due ON sources (next_check_at) WHERE status = 'ACTIVE';

CREATE TABLE watches (
    id               uuid         PRIMARY KEY,
    project_id       uuid         NOT NULL REFERENCES projects (id) ON DELETE CASCADE,
    source_id        uuid         NOT NULL REFERENCES sources (id) ON DELETE CASCADE,
    name             varchar(200),
    mode             varchar(20)  NOT NULL,
    section_keys     jsonb        NOT NULL DEFAULT '[]'::jsonb,
    interval_hours   integer      NOT NULL,
    notify_on_change boolean      NOT NULL DEFAULT true,
    status           varchar(30)  NOT NULL,
    created_by       uuid         NOT NULL REFERENCES users (id),
    created_at       timestamptz  NOT NULL,
    CONSTRAINT uq_watches_project_source UNIQUE (project_id, source_id),
    CONSTRAINT ck_watches_mode CHECK (mode IN ('WHOLE_PAGE', 'SECTIONS')),
    CONSTRAINT ck_watches_status CHECK (
        status IN ('ACTIVE', 'PAUSED', 'PAUSED_BY_ADMIN', 'ERROR', 'UNSUPPORTED')
    ),
    CONSTRAINT ck_watches_interval CHECK (interval_hours > 0),
    CONSTRAINT ck_watches_section_keys CHECK (jsonb_typeof(section_keys) = 'array')
);

CREATE TABLE source_versions (
    id              uuid          PRIMARY KEY,
    source_id       uuid          NOT NULL REFERENCES sources (id) ON DELETE CASCADE,
    fetched_at      timestamptz   NOT NULL,
    title           text,
    content_sha256  varchar(64)   NOT NULL,
    normalized_text text          NOT NULL,
    byte_count      bigint        NOT NULL,
    http_status     integer       NOT NULL,
    CONSTRAINT ck_source_versions_bytes CHECK (byte_count >= 0),
    CONSTRAINT ck_source_versions_http_status CHECK (http_status BETWEEN 100 AND 599)
);

CREATE INDEX ix_source_versions_source_fetched
    ON source_versions (source_id, fetched_at DESC);

CREATE TABLE source_sections (
    id             uuid          PRIMARY KEY,
    version_id     uuid          NOT NULL REFERENCES source_versions (id) ON DELETE CASCADE,
    position       integer       NOT NULL,
    stable_key     varchar(500)  NOT NULL,
    title          text          NOT NULL,
    body_text      text          NOT NULL,
    section_sha256 varchar(64)   NOT NULL,
    CONSTRAINT uq_source_sections_version_position UNIQUE (version_id, position),
    CONSTRAINT uq_source_sections_version_key UNIQUE (version_id, stable_key),
    CONSTRAINT ck_source_sections_position CHECK (position >= 0)
);

CREATE TABLE monitor_runs (
    id          uuid         PRIMARY KEY,
    source_id   uuid         NOT NULL REFERENCES sources (id) ON DELETE CASCADE,
    trigger     varchar(20)  NOT NULL,
    started_at  timestamptz  NOT NULL,
    finished_at timestamptz,
    outcome     varchar(30),
    http_status integer,
    error_code  varchar(64),
    duration_ms bigint,
    bytes       bigint,
    CONSTRAINT ck_monitor_runs_trigger CHECK (trigger IN ('BASELINE', 'SCHEDULED', 'MANUAL', 'TICK')),
    CONSTRAINT ck_monitor_runs_outcome CHECK (
        outcome IS NULL OR outcome IN (
            'BASELINE', 'UNCHANGED', 'NOT_MODIFIED', 'CHANGED',
            'FAILED_RETRYABLE', 'FAILED_PERMANENT', 'BLOCKED'
        )
    ),
    CONSTRAINT ck_monitor_runs_http_status CHECK (http_status IS NULL OR http_status BETWEEN 100 AND 599),
    CONSTRAINT ck_monitor_runs_duration CHECK (duration_ms IS NULL OR duration_ms >= 0),
    CONSTRAINT ck_monitor_runs_bytes CHECK (bytes IS NULL OR bytes >= 0)
);

CREATE INDEX ix_monitor_runs_source_started
    ON monitor_runs (source_id, started_at DESC);
