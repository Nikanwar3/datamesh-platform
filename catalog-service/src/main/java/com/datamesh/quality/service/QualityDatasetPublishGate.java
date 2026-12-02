package com.datamesh.quality.service;

import com.datamesh.catalog.service.DatasetPublishGate;
import com.datamesh.common.exception.BusinessRuleViolationException;
import com.datamesh.quality.domain.QualityCheckStatus;
import com.datamesh.quality.domain.QualityResult;
import com.datamesh.quality.domain.QualityRule;
import com.datamesh.quality.repository.QualityResultRepository;
import com.datamesh.quality.repository.QualityRuleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class QualityDatasetPublishGate implements DatasetPublishGate {

    private final QualityRuleRepository qualityRuleRepository;
    private final QualityResultRepository qualityResultRepository;

    @Override
    @Transactional(readOnly = true)
    public void checkPublishable(UUID datasetId) {
        List<QualityRule> mandatoryRules = qualityRuleRepository.findByDatasetIdAndMandatoryTrue(datasetId);
        List<String> violations = new ArrayList<>();

        for (QualityRule rule : mandatoryRules) {
            Optional<QualityResult> latest = qualityResultRepository.findFirstByRuleIdOrderByCreatedAtDesc(rule.getId());
            if (latest.isEmpty()) {
                violations.add("Mandatory rule " + rule.getRuleType() + " on '" + rule.getColumnName() + "' has never been evaluated");
            } else if (latest.get().getStatus() != QualityCheckStatus.PASSED) {
                violations.add("Mandatory rule " + rule.getRuleType() + " on '" + rule.getColumnName() + "' is currently FAILED: " + latest.get().getMessage());
            }
        }

        if (!violations.isEmpty()) {
            throw new BusinessRuleViolationException(
                    "Dataset cannot be published, mandatory quality checks are not satisfied: " + String.join("; ", violations));
        }
    }
}
