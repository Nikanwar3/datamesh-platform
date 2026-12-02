package com.datamesh.schema.domain;

import com.datamesh.catalog.domain.Dataset;
import com.datamesh.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "dataset_versions", uniqueConstraints = {
        @UniqueConstraint(name = "uq_dataset_version_number", columnNames = {"dataset_id", "version_number"})
})
public class SchemaVersion extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "dataset_id", nullable = false)
    private Dataset dataset;

    @Column(name = "version_number", nullable = false)
    private int versionNumber;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "schema_definition", nullable = false, columnDefinition = "jsonb")
    private String schemaDefinitionJson;

    @Enumerated(EnumType.STRING)
    @Column(name = "compatibility_mode", nullable = false, length = 30)
    private CompatibilityMode compatibilityMode = CompatibilityMode.BACKWARD;
}
