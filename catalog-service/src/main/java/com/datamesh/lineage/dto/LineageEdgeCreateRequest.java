package com.datamesh.lineage.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record LineageEdgeCreateRequest(
        @NotNull(message = "sourceDatasetId is required") UUID sourceDatasetId,
        @NotNull(message = "targetDatasetId is required") UUID targetDatasetId,
        String jobName
) {
}
