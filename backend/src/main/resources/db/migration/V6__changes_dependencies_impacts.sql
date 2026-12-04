CREATE TABLE change_events (
    id              uuid         PRIMARY KEY,
    source_id       uuid         NOT NULL REFERENCES sources (id) ON DELETE CASCADE,
    from_version_id uuid         REFERENCES source_versions (id) ON DELETE SET NULL,
    to_version_id   uuid         REFERENCES source_versions (id) ON DELETE SET NULL,
    fingerprint     varchar(64)  NOT NULL,
    sections_changed integer     NOT NULL,
    occurred_at     timestamptz  NOT NULL,
    CONSTRAINT uq_change_events_fingerprint UNIQUE (fingerprint),
    CONSTRAINT ck_change_events_sections CHECK (sections_changed > 0)
);

CREATE INDEX ix_change_events_source_occurred ON change_events (source_id, occurred_at DESC);

CREATE TABLE change_event_sections (
    id              uuid         PRIMARY KEY,
    change_event_id uuid         NOT NULL REFERENCES change_events (id) ON DELETE CASCADE,
    section_key     varchar(500) NOT NULL,
    title           text         NOT NULL,
    change_type     varchar(20)  NOT NULL,
    match_state     varchar(20)  NOT NULL,
    old_text        text,
    new_text        text,
    diff_ops        jsonb        NOT NULL,
    CONSTRAINT ck_change_event_sections_type CHECK (change_type IN ('ADDED', 'REMOVED', 'MODIFIED')),
    CONSTRAINT ck_change_event_sections_state CHECK (match_state IN ('MATCHED', 'UNCERTAIN', 'MISSING')),
    CONSTRAINT ck_change_event_sections_ops CHECK (jsonb_typeof(diff_ops) = 'array')
);

CREATE INDEX ix_change_event_sections_event ON change_event_sections (change_event_id);

CREATE TABLE dependencies (
    id           uuid          PRIMARY KEY,
    watch_id     uuid          NOT NULL REFERENCES watches (id) ON DELETE CASCADE,
    section_key  varchar(500),
    object_type  varchar(30)   NOT NULL,
    external_id  varchar(160)  NOT NULL,
    display_name varchar(200)  NOT NULL,
    description  varchar(2000),
    metadata     jsonb,
    active       boolean       NOT NULL DEFAULT true,
    created_at   timestamptz   NOT NULL,
    CONSTRAINT ck_dependencies_object_type CHECK (object_type IN (
        'SERVICE', 'CODE_COMPONENT', 'WORKFLOW', 'FAQ', 'KNOWLEDGE_RECORD', 'DATASET', 'OTHER'
    )),
    CONSTRAINT ck_dependencies_section_key CHECK (section_key IS NULL OR section_key <> '')
);

CREATE UNIQUE INDEX uq_dependencies_watch_section_external
    ON dependencies (watch_id, coalesce(section_key, ''), external_id);
CREATE INDEX ix_dependencies_watch_section ON dependencies (watch_id, section_key);

CREATE TABLE impacts (
    id               uuid          PRIMARY KEY,
    change_event_id  uuid          NOT NULL REFERENCES change_events (id) ON DELETE CASCADE,
    dependency_id    uuid          NOT NULL REFERENCES dependencies (id) ON DELETE CASCADE,
    project_id       uuid          NOT NULL REFERENCES projects (id) ON DELETE CASCADE,
    match_confidence varchar(20)   NOT NULL,
    review_status    varchar(20)   NOT NULL,
    reviewer_note    varchar(2000),
    reviewed_by      uuid          REFERENCES users (id) ON DELETE SET NULL,
    reviewed_at      timestamptz,
    created_at       timestamptz   NOT NULL,
    CONSTRAINT uq_impacts_event_dependency UNIQUE (change_event_id, dependency_id),
    CONSTRAINT ck_impacts_confidence CHECK (match_confidence IN ('MATCHED', 'UNCERTAIN')),
    CONSTRAINT ck_impacts_review CHECK (review_status IN ('NEW', 'INVESTIGATING', 'RESOLVED', 'DISMISSED'))
);

CREATE INDEX ix_impacts_project_review_created ON impacts (project_id, review_status, created_at DESC);
CREATE INDEX ix_impacts_dependency ON impacts (dependency_id);
