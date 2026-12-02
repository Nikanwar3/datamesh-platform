package com.datamesh.lineage.dto;

import java.time.Instant;
import java.util.UUID;

public record LineageEdgeResponse(
        UUID id,
        UUID sourceDatasetId,
        String sourceDatasetName,
        UUID targetDatasetId,
        String targetDatasetName,
        String jobName,
        Instant createdAt
) {
}
