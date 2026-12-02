package com.datamesh.lineage.openlineage;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.List;

/**
 * Minimal subset of the OpenLineage RunEvent spec (https://openlineage.io/docs/spec/object-model)
 * needed to capture pipeline execution state and derive lineage edges. A full OpenLineage client
 * payload carries many more optional facets; unknown fields are ignored by Jackson.
 */
public record OpenLineageEventRequest(
        @NotBlank(message = "eventType is required") String eventType,
        @NotNull(message = "eventTime is required") Instant eventTime,
        @NotNull(message = "run is required") @Valid RunRef run,
        @NotNull(message = "job is required") @Valid JobRef job,
        List<@Valid DatasetRef> inputs,
        List<@Valid DatasetRef> outputs
) {
    public record RunRef(@NotNull(message = "runId is required") java.util.UUID runId) {
    }

    public record JobRef(
            @NotBlank(message = "job.namespace is required") String namespace,
            @NotBlank(message = "job.name is required") String name) {
    }

    public record DatasetRef(
            @NotBlank(message = "dataset.namespace is required") String namespace,
            @NotBlank(message = "dataset.name is required") String name) {
    }
}
