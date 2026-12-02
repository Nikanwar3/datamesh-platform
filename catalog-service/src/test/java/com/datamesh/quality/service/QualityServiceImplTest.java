package com.datamesh.quality.service;

import com.datamesh.catalog.domain.Dataset;
import com.datamesh.catalog.repository.DatasetRepository;
import com.datamesh.common.exception.ResourceNotFoundException;
import com.datamesh.quality.domain.QualityResult;
import com.datamesh.quality.domain.QualityRule;
import com.datamesh.quality.domain.QualityRuleType;
import com.datamesh.quality.dto.QualityResultResponse;
import com.datamesh.quality.dto.QualityRuleCreateRequest;
import com.datamesh.quality.dto.QualityRuleResponse;
import com.datamesh.quality.dto.QualityValidationRequest;
import com.datamesh.quality.engine.QualityCheckEngine;
import com.datamesh.quality.repository.QualityResultRepository;
import com.datamesh.quality.repository.QualityRuleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QualityServiceImplTest {

    @Mock
    private QualityRuleRepository qualityRuleRepository;

    @Mock
    private QualityResultRepository qualityResultRepository;

    @Mock
    private DatasetRepository datasetRepository;

    private QualityService qualityService;

    @BeforeEach
    void setUp() {
        qualityService = new QualityServiceImpl(qualityRuleRepository, qualityResultRepository,
                datasetRepository, new QualityCheckEngine());
    }

    private Dataset dataset(UUID id) {
        Dataset dataset = new Dataset();
        dataset.setId(id);
        dataset.setNamespace("commerce");
        dataset.setName("orders");
        return dataset;
    }

    @Test
    void createRule_whenDatasetExists_persistsRule() {
        UUID datasetId = UUID.randomUUID();
        when(datasetRepository.findById(datasetId)).thenReturn(Optional.of(dataset(datasetId)));
        when(qualityRuleRepository.save(any(QualityRule.class))).thenAnswer(inv -> {
            QualityRule rule = inv.getArgument(0);
            rule.setId(UUID.randomUUID());
            return rule;
        });

        QualityRuleResponse response = qualityService.createRule(datasetId,
                new QualityRuleCreateRequest(QualityRuleType.NOT_NULL, "customer_id", null, true, "must have customer"));

        assertThat(response.ruleType()).isEqualTo(QualityRuleType.NOT_NULL);
        assertThat(response.mandatory()).isTrue();
    }

    @Test
    void createRule_whenDatasetMissing_throwsResourceNotFound() {
        UUID datasetId = UUID.randomUUID();
        when(datasetRepository.findById(datasetId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> qualityService.createRule(datasetId,
                new QualityRuleCreateRequest(QualityRuleType.NOT_NULL, "customer_id", null, true, null)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void validate_runsEveryRegisteredRuleAndPersistsOneResultEach() {
        UUID datasetId = UUID.randomUUID();
        Dataset ds = dataset(datasetId);
        when(datasetRepository.findById(datasetId)).thenReturn(Optional.of(ds));

        QualityRule notNullRule = new QualityRule();
        notNullRule.setId(UUID.randomUUID());
        notNullRule.setDataset(ds);
        notNullRule.setRuleType(QualityRuleType.NOT_NULL);
        notNullRule.setColumnName("customer_id");

        QualityRule uniqueRule = new QualityRule();
        uniqueRule.setId(UUID.randomUUID());
        uniqueRule.setDataset(ds);
        uniqueRule.setRuleType(QualityRuleType.UNIQUE);
        uniqueRule.setColumnName("customer_id");

        when(qualityRuleRepository.findByDatasetId(datasetId)).thenReturn(List.of(notNullRule, uniqueRule));
        when(qualityResultRepository.save(any(QualityResult.class))).thenAnswer(inv -> {
            QualityResult r = inv.getArgument(0);
            r.setId(UUID.randomUUID());
            return r;
        });

        List<Map<String, Object>> records = List.of(
                Map.of("customer_id", "c1"),
                Map.of("customer_id", "c1"));

        List<QualityResultResponse> results = qualityService.validate(datasetId, new QualityValidationRequest(records));

        assertThat(results).hasSize(2);
        assertThat(results).extracting(QualityResultResponse::ruleType)
                .containsExactlyInAnyOrder(QualityRuleType.NOT_NULL, QualityRuleType.UNIQUE);
    }
}
