package com.datamesh.quality.dto;

import com.datamesh.quality.domain.QualityRuleType;

import java.math.BigDecimal;
import java.util.UUID;

public record QualityRuleResponse(
        UUID id,
        UUID datasetId,
        QualityRuleType ruleType,
        String columnName,
        BigDecimal thresholdValue,
        boolean mandatory,
        String description
) {
}
