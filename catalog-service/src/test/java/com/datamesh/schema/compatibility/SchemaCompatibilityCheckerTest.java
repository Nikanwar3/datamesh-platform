package com.datamesh.schema.compatibility;

import com.datamesh.schema.domain.CompatibilityMode;
import com.datamesh.schema.domain.FieldType;
import com.datamesh.schema.dto.CompatibilityResult;
import com.datamesh.schema.dto.FieldDefinition;
import com.datamesh.schema.dto.SchemaDefinition;
import com.datamesh.schema.dto.SchemaDiff;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SchemaCompatibilityCheckerTest {

    private final SchemaCompatibilityChecker checker = new SchemaCompatibilityChecker();

    private FieldDefinition field(String name, FieldType type, boolean nullable) {
        return new FieldDefinition(name, type, nullable);
    }

    @Test
    void diff_detectsAddedRemovedAndModifiedFields() {
        SchemaDefinition oldSchema = new SchemaDefinition(List.of(
                field("id", FieldType.LONG, false),
                field("name", FieldType.STRING, false),
                field("legacy_code", FieldType.STRING, true)
        ));
        SchemaDefinition newSchema = new SchemaDefinition(List.of(
                field("id", FieldType.LONG, false),
                field("name", FieldType.STRING, true),
                field("email", FieldType.STRING, true)
        ));

        SchemaDiff diff = checker.diff(oldSchema, newSchema);

        assertThat(diff.addedFields()).extracting(FieldDefinition::name).containsExactly("email");
        assertThat(diff.removedFields()).extracting(FieldDefinition::name).containsExactly("legacy_code");
        assertThat(diff.modifiedFields()).hasSize(1);
        assertThat(diff.modifiedFields().get(0).name()).isEqualTo("name");
        assertThat(diff.modifiedFields().get(0).nullabilityChanged()).isTrue();
    }

    @Test
    void backward_addingNullableField_isCompatible() {
        SchemaDefinition oldSchema = new SchemaDefinition(List.of(field("id", FieldType.LONG, false)));
        SchemaDefinition newSchema = new SchemaDefinition(List.of(
                field("id", FieldType.LONG, false),
                field("email", FieldType.STRING, true)));

        CompatibilityResult result = checker.check(CompatibilityMode.BACKWARD, oldSchema, newSchema);

        assertThat(result.compatible()).isTrue();
    }

    @Test
    void backward_addingNonNullableField_isIncompatible() {
        SchemaDefinition oldSchema = new SchemaDefinition(List.of(field("id", FieldType.LONG, false)));
        SchemaDefinition newSchema = new SchemaDefinition(List.of(
                field("id", FieldType.LONG, false),
                field("email", FieldType.STRING, false)));

        CompatibilityResult result = checker.check(CompatibilityMode.BACKWARD, oldSchema, newSchema);

        assertThat(result.compatible()).isFalse();
        assertThat(result.violations()).anyMatch(v -> v.contains("email"));
    }

    @Test
    void backward_removingAnyField_isCompatible() {
        SchemaDefinition oldSchema = new SchemaDefinition(List.of(
                field("id", FieldType.LONG, false),
                field("legacy", FieldType.STRING, false)));
        SchemaDefinition newSchema = new SchemaDefinition(List.of(field("id", FieldType.LONG, false)));

        CompatibilityResult result = checker.check(CompatibilityMode.BACKWARD, oldSchema, newSchema);

        assertThat(result.compatible()).isTrue();
    }

    @Test
    void forward_removingNonNullableField_isIncompatible() {
        SchemaDefinition oldSchema = new SchemaDefinition(List.of(
                field("id", FieldType.LONG, false),
                field("name", FieldType.STRING, false)));
        SchemaDefinition newSchema = new SchemaDefinition(List.of(field("id", FieldType.LONG, false)));

        CompatibilityResult result = checker.check(CompatibilityMode.FORWARD, oldSchema, newSchema);

        assertThat(result.compatible()).isFalse();
        assertThat(result.violations()).anyMatch(v -> v.contains("name"));
    }

    @Test
    void forward_addingAnyField_isCompatible() {
        SchemaDefinition oldSchema = new SchemaDefinition(List.of(field("id", FieldType.LONG, false)));
        SchemaDefinition newSchema = new SchemaDefinition(List.of(
                field("id", FieldType.LONG, false),
                field("email", FieldType.STRING, false)));

        CompatibilityResult result = checker.check(CompatibilityMode.FORWARD, oldSchema, newSchema);

        assertThat(result.compatible()).isTrue();
    }

    @Test
    void typeWidening_intToLong_isCompatibleBothWays() {
        SchemaDefinition oldSchema = new SchemaDefinition(List.of(field("amount", FieldType.INT, false)));
        SchemaDefinition newSchema = new SchemaDefinition(List.of(field("amount", FieldType.LONG, false)));

        assertThat(checker.check(CompatibilityMode.BACKWARD, oldSchema, newSchema).compatible()).isTrue();
        assertThat(checker.check(CompatibilityMode.FORWARD, oldSchema, newSchema).compatible()).isTrue();
    }

    @Test
    void typeChange_stringToInt_isIncompatible() {
        SchemaDefinition oldSchema = new SchemaDefinition(List.of(field("code", FieldType.STRING, false)));
        SchemaDefinition newSchema = new SchemaDefinition(List.of(field("code", FieldType.INT, false)));

        CompatibilityResult result = checker.check(CompatibilityMode.FULL, oldSchema, newSchema);

        assertThat(result.compatible()).isFalse();
    }

    @Test
    void fullCompatibility_requiresBothBackwardAndForward() {
        SchemaDefinition oldSchema = new SchemaDefinition(List.of(
                field("id", FieldType.LONG, false),
                field("name", FieldType.STRING, false)));
        // Removing a non-nullable field breaks FORWARD even though it's fine for BACKWARD.
        SchemaDefinition newSchema = new SchemaDefinition(List.of(field("id", FieldType.LONG, false)));

        assertThat(checker.check(CompatibilityMode.BACKWARD, oldSchema, newSchema).compatible()).isTrue();
        assertThat(checker.check(CompatibilityMode.FORWARD, oldSchema, newSchema).compatible()).isFalse();
        assertThat(checker.check(CompatibilityMode.FULL, oldSchema, newSchema).compatible()).isFalse();
    }

    @Test
    void noneMode_allowsAnyChange() {
        SchemaDefinition oldSchema = new SchemaDefinition(List.of(field("code", FieldType.STRING, false)));
        SchemaDefinition newSchema = new SchemaDefinition(List.of(field("code", FieldType.INT, false)));

        CompatibilityResult result = checker.check(CompatibilityMode.NONE, oldSchema, newSchema);

        assertThat(result.compatible()).isTrue();
    }
}
