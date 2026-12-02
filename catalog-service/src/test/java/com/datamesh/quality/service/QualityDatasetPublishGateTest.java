package com.datamesh.quality.service;

import com.datamesh.common.exception.BusinessRuleViolationException;
import com.datamesh.quality.domain.QualityCheckStatus;
import com.datamesh.quality.domain.QualityResult;
import com.datamesh.quality.domain.QualityRule;
import com.datamesh.quality.domain.QualityRuleType;
import com.datamesh.quality.repository.QualityResultRepository;
import com.datamesh.quality.repository.QualityRuleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QualityDatasetPublishGateTest {

    @Mock
    private QualityRuleRepository qualityRuleRepository;

    @Mock
    private QualityResultRepository qualityResultRepository;

    private QualityDatasetPublishGate gate;

    @BeforeEach
    void setUp() {
        gate = new QualityDatasetPublishGate(qualityRuleRepository, qualityResultRepository);
    }

    private QualityRule mandatoryRule(UUID id) {
        QualityRule rule = new QualityRule();
        rule.setId(id);
        rule.setRuleType(QualityRuleType.NOT_NULL);
        rule.setColumnName("customer_id");
        rule.setMandatory(true);
        return rule;
    }

    @Test
    void checkPublishable_whenNoMandatoryRules_doesNotThrow() {
        UUID datasetId = UUID.randomUUID();
        when(qualityRuleRepository.findByDatasetIdAndMandatoryTrue(datasetId)).thenReturn(List.of());

        assertThatCode(() -> gate.checkPublishable(datasetId)).doesNotThrowAnyException();
    }

    @Test
    void checkPublishable_whenMandatoryRuleNeverEvaluated_throws() {
        UUID datasetId = UUID.randomUUID();
        QualityRule rule = mandatoryRule(UUID.randomUUID());
        when(qualityRuleRepository.findByDatasetIdAndMandatoryTrue(datasetId)).thenReturn(List.of(rule));
        when(qualityResultRepository.findFirstByRuleIdOrderByCreatedAtDesc(rule.getId())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> gate.checkPublishable(datasetId))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessageContaining("never been evaluated");
    }

    @Test
    void checkPublishable_whenLatestResultFailed_throws() {
        UUID datasetId = UUID.randomUUID();
        QualityRule rule = mandatoryRule(UUID.randomUUID());
        QualityResult failedResult = new QualityResult();
        failedResult.setStatus(QualityCheckStatus.FAILED);
        failedResult.setMessage("2 nulls found");
        when(qualityRuleRepository.findByDatasetIdAndMandatoryTrue(datasetId)).thenReturn(List.of(rule));
        when(qualityResultRepository.findFirstByRuleIdOrderByCreatedAtDesc(rule.getId()))
                .thenReturn(Optional.of(failedResult));

        assertThatThrownBy(() -> gate.checkPublishable(datasetId))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessageContaining("2 nulls found");
    }

    @Test
    void checkPublishable_whenLatestResultPassed_doesNotThrow() {
        UUID datasetId = UUID.randomUUID();
        QualityRule rule = mandatoryRule(UUID.randomUUID());
        QualityResult passedResult = new QualityResult();
        passedResult.setStatus(QualityCheckStatus.PASSED);
        when(qualityRuleRepository.findByDatasetIdAndMandatoryTrue(datasetId)).thenReturn(List.of(rule));
        when(qualityResultRepository.findFirstByRuleIdOrderByCreatedAtDesc(rule.getId()))
                .thenReturn(Optional.of(passedResult));

        assertThatCode(() -> gate.checkPublishable(datasetId)).doesNotThrowAnyException();
    }
}
