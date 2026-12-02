package com.datamesh.pipeline.service;

import com.datamesh.pipeline.domain.PipelineRun;
import com.datamesh.pipeline.domain.RunState;
import com.datamesh.pipeline.dto.PipelineRunResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.UUID;

public interface PipelineRunService {

    /**
     * Upserts a pipeline run by its OpenLineage {@code runId}: the first event for a run creates it,
     * subsequent events (RUNNING/COMPLETE/FAIL/ABORT) transition its state.
     */
    PipelineRun recordEvent(String jobNamespace, String jobName, UUID runId, RunState state,
                            Instant eventTime, String errorMessage);

    PipelineRunResponse getById(UUID id);

    PipelineRunResponse getByRunId(UUID runId);

    Page<PipelineRunResponse> search(String jobNamespace, String jobName, Pageable pageable);
}
