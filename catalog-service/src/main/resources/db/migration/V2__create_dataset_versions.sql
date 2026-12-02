CREATE TABLE dataset_versions (
    id                  UUID PRIMARY KEY,
    dataset_id          UUID NOT NULL REFERENCES datasets (id) ON DELETE CASCADE,
    version_number      INTEGER NOT NULL,
    schema_definition   JSONB NOT NULL,
    compatibility_mode  VARCHAR(30) NOT NULL DEFAULT 'BACKWARD',
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    version             BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_dataset_version_number UNIQUE (dataset_id, version_number)
);

CREATE INDEX idx_dataset_versions_dataset_id ON dataset_versions (dataset_id);
CREATE INDEX idx_dataset_versions_created_at ON dataset_versions (created_at);
