package com.datamesh.schema.dto;

import java.util.List;

public record SchemaDiff(
        List<FieldDefinition> addedFields,
        List<FieldDefinition> removedFields,
        List<FieldChange> modifiedFields
) {
    public boolean isEmpty() {
        return addedFields.isEmpty() && removedFields.isEmpty() && modifiedFields.isEmpty();
    }
}
