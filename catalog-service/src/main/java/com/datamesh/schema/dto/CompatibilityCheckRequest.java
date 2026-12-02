package com.datamesh.schema.dto;

import com.datamesh.schema.domain.CompatibilityMode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public record CompatibilityCheckRequest(
        @NotNull(message = "schema definition is required") @Valid SchemaDefinition schemaDefinition,
        @NotNull(message = "compatibilityMode is required") CompatibilityMode compatibilityMode
) {
}
