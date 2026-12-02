package com.datamesh.pipeline.domain;

import com.datamesh.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "pipeline_runs", uniqueConstraints = {
        @UniqueConstraint(name = "uq_pipeline_run_id", columnNames = {"run_id"})
})
public class PipelineRun extends BaseEntity {

    @Column(name = "job_namespace", nullable = false, length = 150)
    private String jobNamespace;

    @Column(name = "job_name", nullable = false, length = 150)
    private String jobName;

    @Column(name = "run_id", nullable = false)
    private java.util.UUID runId;

    @Enumerated(EnumType.STRING)
    @Column(name = "state", nullable = false, length = 30)
    private RunState state;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "ended_at")
    private Instant endedAt;

    @Column(name = "error_message", length = 2000)
    private String errorMessage;
}
