CREATE TABLE quality_rules (
    id              UUID PRIMARY KEY,
    dataset_id      UUID NOT NULL REFERENCES datasets (id) ON DELETE CASCADE,
    rule_type       VARCHAR(30) NOT NULL,
    column_name     VARCHAR(150) NOT NULL,
    threshold_value NUMERIC(38, 6),
    mandatory       BOOLEAN NOT NULL DEFAULT FALSE,
    description     VARCHAR(500),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX idx_quality_rules_dataset_id ON quality_rules (dataset_id);

CREATE TABLE quality_results (
    id              UUID PRIMARY KEY,
    dataset_id      UUID NOT NULL REFERENCES datasets (id) ON DELETE CASCADE,
    rule_id         UUID NOT NULL REFERENCES quality_rules (id) ON DELETE CASCADE,
    status          VARCHAR(30) NOT NULL,
    records_checked BIGINT NOT NULL DEFAULT 0,
    records_failed  BIGINT NOT NULL DEFAULT 0,
    message         VARCHAR(1000),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX idx_quality_results_dataset_id ON quality_results (dataset_id, created_at);
CREATE INDEX idx_quality_results_rule_id ON quality_results (rule_id, created_at);
