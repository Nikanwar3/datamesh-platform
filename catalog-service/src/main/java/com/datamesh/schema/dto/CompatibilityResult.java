package com.datamesh.schema.dto;

import com.datamesh.schema.domain.CompatibilityMode;

import java.util.List;

public record CompatibilityResult(
        boolean compatible,
        CompatibilityMode mode,
        List<String> violations,
        SchemaDiff diff
) {
}
