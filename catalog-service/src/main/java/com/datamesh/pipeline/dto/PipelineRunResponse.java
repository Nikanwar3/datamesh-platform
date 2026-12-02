package com.datamesh.pipeline.dto;

import com.datamesh.pipeline.domain.RunState;

import java.time.Instant;
import java.util.UUID;

public record PipelineRunResponse(
        UUID id,
        String jobNamespace,
        String jobName,
        UUID runId,
        RunState state,
        Instant startedAt,
        Instant endedAt,
        String errorMessage
) {
}
