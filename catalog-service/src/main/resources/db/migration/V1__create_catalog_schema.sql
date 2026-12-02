CREATE TABLE datasets (
    id              UUID PRIMARY KEY,
    name            VARCHAR(150) NOT NULL,
    namespace       VARCHAR(150) NOT NULL,
    description     VARCHAR(2000),
    storage_location VARCHAR(1000),
    lifecycle_stage VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    publishing_status VARCHAR(30) NOT NULL DEFAULT 'UNPUBLISHED',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    version         BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_dataset_namespace_name UNIQUE (namespace, name)
);

CREATE INDEX idx_datasets_namespace ON datasets (namespace);
CREATE INDEX idx_datasets_lifecycle_stage ON datasets (lifecycle_stage);
CREATE INDEX idx_datasets_publishing_status ON datasets (publishing_status);
CREATE INDEX idx_datasets_created_at ON datasets (created_at);

CREATE TABLE dataset_owners (
    id              UUID PRIMARY KEY,
    dataset_id      UUID NOT NULL REFERENCES datasets (id) ON DELETE CASCADE,
    owner_name      VARCHAR(150) NOT NULL,
    owner_email     VARCHAR(250) NOT NULL,
    owner_type      VARCHAR(30) NOT NULL DEFAULT 'INDIVIDUAL',
    is_primary      BOOLEAN NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX idx_dataset_owners_dataset_id ON dataset_owners (dataset_id);
CREATE INDEX idx_dataset_owners_owner_email ON dataset_owners (owner_email);

CREATE TABLE dataset_tags (
    id              UUID PRIMARY KEY,
    dataset_id      UUID NOT NULL REFERENCES datasets (id) ON DELETE CASCADE,
    tag             VARCHAR(100) NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    version         BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_dataset_tag UNIQUE (dataset_id, tag)
);

CREATE INDEX idx_dataset_tags_dataset_id ON dataset_tags (dataset_id);
CREATE INDEX idx_dataset_tags_tag ON dataset_tags (tag);
