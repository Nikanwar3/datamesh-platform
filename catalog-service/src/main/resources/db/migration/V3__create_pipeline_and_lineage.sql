CREATE TABLE pipeline_runs (
    id              UUID PRIMARY KEY,
    job_namespace   VARCHAR(150) NOT NULL,
    job_name        VARCHAR(150) NOT NULL,
    run_id          UUID NOT NULL,
    state           VARCHAR(30) NOT NULL,
    started_at      TIMESTAMPTZ,
    ended_at        TIMESTAMPTZ,
    error_message   VARCHAR(2000),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    version         BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_pipeline_run_id UNIQUE (run_id)
);

CREATE INDEX idx_pipeline_runs_job ON pipeline_runs (job_namespace, job_name);
CREATE INDEX idx_pipeline_runs_state ON pipeline_runs (state);

CREATE TABLE lineage_edges (
    id                  UUID PRIMARY KEY,
    source_dataset_id   UUID NOT NULL REFERENCES datasets (id) ON DELETE CASCADE,
    target_dataset_id   UUID NOT NULL REFERENCES datasets (id) ON DELETE CASCADE,
    job_name            VARCHAR(150),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    version             BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_lineage_edge_source_target UNIQUE (source_dataset_id, target_dataset_id)
);

CREATE INDEX idx_lineage_edges_source ON lineage_edges (source_dataset_id);
CREATE INDEX idx_lineage_edges_target ON lineage_edges (target_dataset_id);
