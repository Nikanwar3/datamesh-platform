package com.datamesh.schema.service;

import com.datamesh.catalog.domain.Dataset;
import com.datamesh.catalog.repository.DatasetRepository;
import com.datamesh.common.exception.BusinessRuleViolationException;
import com.datamesh.common.exception.ResourceNotFoundException;
import com.datamesh.events.outbox.service.OutboxEventPublisher;
import com.datamesh.schema.compatibility.SchemaCompatibilityChecker;
import com.datamesh.schema.domain.CompatibilityMode;
import com.datamesh.schema.domain.FieldType;
import com.datamesh.schema.domain.SchemaVersion;
import com.datamesh.schema.dto.FieldDefinition;
import com.datamesh.schema.dto.SchemaDefinition;
import com.datamesh.schema.dto.SchemaRegisterRequest;
import com.datamesh.schema.dto.SchemaVersionResponse;
import com.datamesh.schema.repository.SchemaVersionRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SchemaServiceImplTest {

    @Mock
    private SchemaVersionRepository schemaVersionRepository;

    @Mock
    private DatasetRepository datasetRepository;

    @Mock
    private OutboxEventPublisher outboxEventPublisher;

    private SchemaService schemaService;

    @BeforeEach
    void setUp() {
        schemaService = new SchemaServiceImpl(schemaVersionRepository, datasetRepository,
                new SchemaCompatibilityChecker(), new ObjectMapper(), outboxEventPublisher);
    }

    private Dataset dataset(UUID id) {
        Dataset dataset = new Dataset();
        dataset.setId(id);
        dataset.setName("orders");
        dataset.setNamespace("commerce");
        return dataset;
    }

    @Test
    void registerSchema_whenFirstVersion_startsAtOne() {
        UUID datasetId = UUID.randomUUID();
        when(datasetRepository.findById(datasetId)).thenReturn(Optional.of(dataset(datasetId)));
        when(schemaVersionRepository.findFirstByDatasetIdOrderByVersionNumberDesc(datasetId))
                .thenReturn(Optional.empty());
        when(schemaVersionRepository.save(any(SchemaVersion.class))).thenAnswer(invocation -> {
            SchemaVersion sv = invocation.getArgument(0);
            sv.setId(UUID.randomUUID());
            return sv;
        });

        SchemaRegisterRequest request = new SchemaRegisterRequest(
                new SchemaDefinition(List.of(new FieldDefinition("id", FieldType.LONG, false))),
                CompatibilityMode.BACKWARD);

        SchemaVersionResponse response = schemaService.registerSchema(datasetId, request);

        assertThat(response.versionNumber()).isEqualTo(1);
    }

    @Test
    void registerSchema_whenIncompatibleWithLatest_throwsBusinessRuleViolation() {
        UUID datasetId = UUID.randomUUID();
        when(datasetRepository.findById(datasetId)).thenReturn(Optional.of(dataset(datasetId)));

        SchemaVersion existing = new SchemaVersion();
        existing.setVersionNumber(1);
        existing.setSchemaDefinitionJson(
                "{\"fields\":[{\"name\":\"id\",\"type\":\"LONG\",\"nullable\":false}]}");
        when(schemaVersionRepository.findFirstByDatasetIdOrderByVersionNumberDesc(datasetId))
                .thenReturn(Optional.of(existing));

        SchemaRegisterRequest request = new SchemaRegisterRequest(
                new SchemaDefinition(List.of(
                        new FieldDefinition("id", FieldType.LONG, false),
                        new FieldDefinition("email", FieldType.STRING, false))),
                CompatibilityMode.BACKWARD);

        assertThatThrownBy(() -> schemaService.registerSchema(datasetId, request))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessageContaining("email");
    }

    @Test
    void getLatest_whenNoSchemaRegistered_throwsResourceNotFound() {
        UUID datasetId = UUID.randomUUID();
        when(datasetRepository.findById(datasetId)).thenReturn(Optional.of(dataset(datasetId)));
        when(schemaVersionRepository.findFirstByDatasetIdOrderByVersionNumberDesc(datasetId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> schemaService.getLatest(datasetId))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void registerSchema_whenDatasetMissing_throwsResourceNotFound() {
        UUID datasetId = UUID.randomUUID();
        when(datasetRepository.findById(datasetId)).thenReturn(Optional.empty());

        SchemaRegisterRequest request = new SchemaRegisterRequest(
                new SchemaDefinition(List.of(new FieldDefinition("id", FieldType.LONG, false))),
                CompatibilityMode.NONE);

        assertThatThrownBy(() -> schemaService.registerSchema(datasetId, request))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
