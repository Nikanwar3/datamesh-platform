package com.datamesh.schema.compatibility;

import com.datamesh.schema.domain.CompatibilityMode;
import com.datamesh.schema.domain.FieldType;
import com.datamesh.schema.dto.CompatibilityResult;
import com.datamesh.schema.dto.FieldChange;
import com.datamesh.schema.dto.FieldDefinition;
import com.datamesh.schema.dto.SchemaDefinition;
import com.datamesh.schema.dto.SchemaDiff;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Computes field-level diffs between two schema versions and evaluates
 * BACKWARD / FORWARD / FULL compatibility between them.
 *
 * Semantics (deliberately simplified, documented here rather than left implicit):
 *  - BACKWARD: a consumer using the NEW schema must be able to read data written with the OLD schema.
 *    Removing a field is safe (new readers simply ignore data they no longer declare).
 *    Adding a field is only safe if it is nullable (old records have no value for it).
 *    A type change is only safe if the new type is a widening of the old type.
 *  - FORWARD: a consumer using the OLD schema must be able to read data written with the NEW schema.
 *    Adding a field is always safe (old readers ignore fields they don't know about).
 *    Removing a field is only safe if it was nullable (old readers can tolerate a missing optional value)
 *    — removing a non-nullable field breaks old readers that require it.
 *    A type change is only safe if the new type is a widening of the old type.
 *  - FULL: both BACKWARD and FORWARD must hold.
 *  - NONE: no checks are enforced.
 */
@Component
public class SchemaCompatibilityChecker {

    private static final Map<FieldType, Set<FieldType>> WIDENING = Map.of(
            FieldType.INT, Set.of(FieldType.LONG, FieldType.DOUBLE, FieldType.FLOAT),
            FieldType.LONG, Set.of(FieldType.DOUBLE),
            FieldType.FLOAT, Set.of(FieldType.DOUBLE)
    );

    public SchemaDiff diff(SchemaDefinition oldSchema, SchemaDefinition newSchema) {
        Map<String, FieldDefinition> oldFields = index(oldSchema);
        Map<String, FieldDefinition> newFields = index(newSchema);

        List<FieldDefinition> added = new ArrayList<>();
        List<FieldDefinition> removed = new ArrayList<>();
        List<FieldChange> modified = new ArrayList<>();

        for (FieldDefinition field : newFields.values()) {
            if (!oldFields.containsKey(field.name())) {
                added.add(field);
            }
        }
        for (FieldDefinition field : oldFields.values()) {
            if (!newFields.containsKey(field.name())) {
                removed.add(field);
            }
        }
        for (FieldDefinition oldField : oldFields.values()) {
            FieldDefinition newField = newFields.get(oldField.name());
            if (newField != null && (oldField.type() != newField.type() || oldField.nullable() != newField.nullable())) {
                modified.add(new FieldChange(oldField.name(), oldField.type(), newField.type(),
                        oldField.nullable(), newField.nullable()));
            }
        }
        return new SchemaDiff(added, removed, modified);
    }

    public CompatibilityResult check(CompatibilityMode mode, SchemaDefinition oldSchema, SchemaDefinition newSchema) {
        SchemaDiff diff = diff(oldSchema, newSchema);
        List<String> violations = switch (mode) {
            case BACKWARD -> backwardViolations(diff);
            case FORWARD -> forwardViolations(diff);
            case FULL -> {
                List<String> all = new ArrayList<>(backwardViolations(diff));
                all.addAll(forwardViolations(diff));
                yield all;
            }
            case NONE -> List.of();
        };
        return new CompatibilityResult(violations.isEmpty(), mode, violations, diff);
    }

    private List<String> backwardViolations(SchemaDiff diff) {
        List<String> violations = new ArrayList<>();
        for (FieldDefinition added : diff.addedFields()) {
            if (!added.nullable()) {
                violations.add("Field '" + added.name() + "' was added as non-nullable; old data has no value for it (BACKWARD violation)");
            }
        }
        for (FieldChange change : diff.modifiedFields()) {
            if (change.typeChanged() && !isWidening(change.oldType(), change.newType())) {
                violations.add("Field '" + change.name() + "' changed type from " + change.oldType()
                        + " to " + change.newType() + ", which is not a safe widening (BACKWARD violation)");
            }
        }
        return violations;
    }

    private List<String> forwardViolations(SchemaDiff diff) {
        List<String> violations = new ArrayList<>();
        for (FieldDefinition removed : diff.removedFields()) {
            if (!removed.nullable()) {
                violations.add("Field '" + removed.name() + "' (non-nullable) was removed; old readers still require it (FORWARD violation)");
            }
        }
        for (FieldChange change : diff.modifiedFields()) {
            if (change.typeChanged() && !isWidening(change.oldType(), change.newType())) {
                violations.add("Field '" + change.name() + "' changed type from " + change.oldType()
                        + " to " + change.newType() + ", which is not a safe widening (FORWARD violation)");
            }
        }
        return violations;
    }

    private boolean isWidening(FieldType oldType, FieldType newType) {
        return WIDENING.getOrDefault(oldType, Set.of()).contains(newType);
    }

    private Map<String, FieldDefinition> index(SchemaDefinition schema) {
        Map<String, FieldDefinition> byName = new LinkedHashMap<>();
        schema.fields().forEach(f -> byName.put(f.name(), f));
        return byName;
    }
}
