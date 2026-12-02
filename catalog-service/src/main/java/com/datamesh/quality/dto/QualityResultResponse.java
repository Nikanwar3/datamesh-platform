package com.datamesh.quality.dto;

import com.datamesh.quality.domain.QualityCheckStatus;
import com.datamesh.quality.domain.QualityRuleType;

import java.time.Instant;
import java.util.UUID;

public record QualityResultResponse(
        UUID id,
        UUID datasetId,
        UUID ruleId,
        QualityRuleType ruleType,
        String columnName,
        QualityCheckStatus status,
        long recordsChecked,
        long recordsFailed,
        String message,
        Instant checkedAt
) {
}
