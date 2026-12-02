package com.datamesh.schema.dto;

import com.datamesh.schema.domain.FieldType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record FieldDefinition(
        @NotBlank(message = "field name is required") String name,
        @NotNull(message = "field type is required") FieldType type,
        boolean nullable
) {
}
