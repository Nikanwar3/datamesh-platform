package com.datamesh.quality.dto;

import com.datamesh.quality.domain.QualityRuleType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record QualityRuleCreateRequest(
        @NotNull(message = "ruleType is required") QualityRuleType ruleType,
        @NotBlank(message = "columnName is required") String columnName,
        BigDecimal thresholdValue,
        boolean mandatory,
        String description
) {
}
