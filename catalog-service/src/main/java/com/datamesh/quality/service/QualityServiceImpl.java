package com.datamesh.quality.service;

import com.datamesh.catalog.domain.Dataset;
import com.datamesh.catalog.repository.DatasetRepository;
import com.datamesh.common.exception.ResourceNotFoundException;
import com.datamesh.quality.domain.QualityResult;
import com.datamesh.quality.domain.QualityRule;
import com.datamesh.quality.dto.QualityResultResponse;
import com.datamesh.quality.dto.QualityRuleCreateRequest;
import com.datamesh.quality.dto.QualityRuleResponse;
import com.datamesh.quality.dto.QualityValidationRequest;
import com.datamesh.quality.engine.QualityCheckEngine;
import com.datamesh.quality.engine.QualityCheckOutcome;
import com.datamesh.quality.repository.QualityResultRepository;
import com.datamesh.quality.repository.QualityRuleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class QualityServiceImpl implements QualityService {

    private final QualityRuleRepository qualityRuleRepository;
    private final QualityResultRepository qualityResultRepository;
    private final DatasetRepository datasetRepository;
    private final QualityCheckEngine qualityCheckEngine;

    @Override
    public QualityRuleResponse createRule(UUID datasetId, QualityRuleCreateRequest request) {
        Dataset dataset = getDatasetOrThrow(datasetId);

        QualityRule rule = new QualityRule();
        rule.setDataset(dataset);
        rule.setRuleType(request.ruleType());
        rule.setColumnName(request.columnName());
        rule.setThresholdValue(request.thresholdValue());
        rule.setMandatory(request.mandatory());
        rule.setDescription(request.description());

        return toRuleResponse(qualityRuleRepository.save(rule));
    }

    @Override
    @Transactional(readOnly = true)
    public List<QualityRuleResponse> listRules(UUID datasetId) {
        getDatasetOrThrow(datasetId);
        return qualityRuleRepository.findByDatasetId(datasetId).stream().map(this::toRuleResponse).toList();
    }

    @Override
    public void deleteRule(UUID datasetId, UUID ruleId) {
        getDatasetOrThrow(datasetId);
        QualityRule rule = qualityRuleRepository.findById(ruleId)
                .orElseThrow(() -> ResourceNotFoundException.of("QualityRule", ruleId));
        if (!rule.getDataset().getId().equals(datasetId)) {
            throw ResourceNotFoundException.of("QualityRule", ruleId);
        }
        qualityRuleRepository.delete(rule);
    }

    @Override
    public List<QualityResultResponse> validate(UUID datasetId, QualityValidationRequest request) {
        Dataset dataset = getDatasetOrThrow(datasetId);
        List<QualityRule> rules = qualityRuleRepository.findByDatasetId(datasetId);

        return rules.stream().map(rule -> {
            QualityCheckOutcome outcome = qualityCheckEngine.evaluate(rule, request.records());

            QualityResult result = new QualityResult();
            result.setDataset(dataset);
            result.setRule(rule);
            result.setStatus(outcome.status());
            result.setRecordsChecked(outcome.recordsChecked());
            result.setRecordsFailed(outcome.recordsFailed());
            result.setMessage(outcome.message());

            return toResultResponse(qualityResultRepository.save(result));
        }).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<QualityResultResponse> getResults(UUID datasetId) {
        getDatasetOrThrow(datasetId);
        return qualityResultRepository.findByDatasetIdOrderByCreatedAtDesc(datasetId).stream()
                .map(this::toResultResponse).toList();
    }

    private Dataset getDatasetOrThrow(UUID datasetId) {
        return datasetRepository.findById(datasetId)
                .orElseThrow(() -> ResourceNotFoundException.of("Dataset", datasetId));
    }

    private QualityRuleResponse toRuleResponse(QualityRule rule) {
        return new QualityRuleResponse(
                rule.getId(), rule.getDataset().getId(), rule.getRuleType(), rule.getColumnName(),
                rule.getThresholdValue(), rule.isMandatory(), rule.getDescription());
    }

    private QualityResultResponse toResultResponse(QualityResult result) {
        return new QualityResultResponse(
                result.getId(), result.getDataset().getId(), result.getRule().getId(),
                result.getRule().getRuleType(), result.getRule().getColumnName(),
                result.getStatus(), result.getRecordsChecked(), result.getRecordsFailed(),
                result.getMessage(), result.getCreatedAt());
    }
}
