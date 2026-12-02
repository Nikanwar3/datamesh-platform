CREATE TABLE metadata_events (
    id              UUID PRIMARY KEY,
    aggregate_type  VARCHAR(30) NOT NULL,
    aggregate_id    UUID NOT NULL,
    event_type      VARCHAR(100) NOT NULL,
    payload         JSONB NOT NULL,
    status          VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    retry_count     INTEGER NOT NULL DEFAULT 0,
    published_at    TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX idx_metadata_events_status ON metadata_events (status, created_at);
CREATE INDEX idx_metadata_events_aggregate ON metadata_events (aggregate_type, aggregate_id);

CREATE TABLE processed_events (
    id              UUID PRIMARY KEY,
    event_id        UUID NOT NULL,
    consumer_group  VARCHAR(150) NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    version         BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_processed_event UNIQUE (event_id, consumer_group)
);
