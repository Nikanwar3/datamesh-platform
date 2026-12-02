package com.datamesh.schema.dto;

import com.datamesh.schema.domain.CompatibilityMode;

import java.time.Instant;
import java.util.UUID;

public record SchemaVersionResponse(
        UUID id,
        UUID datasetId,
        int versionNumber,
        SchemaDefinition schemaDefinition,
        CompatibilityMode compatibilityMode,
        Instant createdAt
) {
}
