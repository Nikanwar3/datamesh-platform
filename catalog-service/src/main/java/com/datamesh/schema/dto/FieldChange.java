package com.datamesh.schema.dto;

import com.datamesh.schema.domain.FieldType;

public record FieldChange(
        String name,
        FieldType oldType,
        FieldType newType,
        boolean oldNullable,
        boolean newNullable
) {
    public boolean typeChanged() {
        return oldType != newType;
    }

    public boolean nullabilityChanged() {
        return oldNullable != newNullable;
    }
}
