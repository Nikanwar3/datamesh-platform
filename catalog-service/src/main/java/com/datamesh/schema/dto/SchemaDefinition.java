package com.datamesh.schema.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record SchemaDefinition(
        @NotEmpty(message = "schema must declare at least one field")
        List<@Valid FieldDefinition> fields
) {
}
