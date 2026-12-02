package com.datamesh.quality.dto;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;
import java.util.Map;

/**
 * A batch of records to validate against a dataset's registered quality rules. In a production
 * deployment this would typically be invoked by the pipeline that just produced the data (e.g. the
 * Spark job in {@code spark-jobs}, after it writes a new Iceberg snapshot) rather than a human.
 */
public record QualityValidationRequest(
        @NotEmpty(message = "records must not be empty") List<Map<String, Object>> records
) {
}
