package com.datamesh.quality.service;

import com.datamesh.quality.dto.QualityResultResponse;
import com.datamesh.quality.dto.QualityRuleCreateRequest;
import com.datamesh.quality.dto.QualityRuleResponse;
import com.datamesh.quality.dto.QualityValidationRequest;

import java.util.List;
import java.util.UUID;

public interface QualityService {

    QualityRuleResponse createRule(UUID datasetId, QualityRuleCreateRequest request);

    List<QualityRuleResponse> listRules(UUID datasetId);

    void deleteRule(UUID datasetId, UUID ruleId);

    List<QualityResultResponse> validate(UUID datasetId, QualityValidationRequest request);

    List<QualityResultResponse> getResults(UUID datasetId);
}
