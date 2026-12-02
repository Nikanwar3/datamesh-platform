package com.datamesh.schema.service;

import com.datamesh.catalog.domain.Dataset;
import com.datamesh.catalog.repository.DatasetRepository;
import com.datamesh.common.exception.BusinessRuleViolationException;
import com.datamesh.common.exception.ResourceNotFoundException;
import com.datamesh.events.outbox.domain.AggregateType;
import com.datamesh.events.outbox.service.OutboxEventPublisher;
import com.datamesh.schema.compatibility.SchemaCompatibilityChecker;
import com.datamesh.schema.domain.CompatibilityMode;
import com.datamesh.schema.domain.SchemaVersion;
import com.datamesh.schema.dto.CompatibilityCheckRequest;
import com.datamesh.schema.dto.CompatibilityResult;
import com.datamesh.schema.dto.SchemaDefinition;
import com.datamesh.schema.dto.SchemaRegisterRequest;
import com.datamesh.schema.dto.SchemaVersionResponse;
import com.datamesh.schema.repository.SchemaVersionRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class SchemaServiceImpl implements SchemaService {

    private final SchemaVersionRepository schemaVersionRepository;
    private final DatasetRepository datasetRepository;
    private final SchemaCompatibilityChecker compatibilityChecker;
    private final ObjectMapper objectMapper;
    private final OutboxEventPublisher outboxEventPublisher;

    @Override
    public SchemaVersionResponse registerSchema(UUID datasetId, SchemaRegisterRequest request) {
        Dataset dataset = getDatasetOrThrow(datasetId);
        Optional<SchemaVersion> latest = schemaVersionRepository.findFirstByDatasetIdOrderByVersionNumberDesc(datasetId);

        if (latest.isPresent() && request.compatibilityMode() != CompatibilityMode.NONE) {
            SchemaDefinition oldSchema = deserialize(latest.get().getSchemaDefinitionJson());
            CompatibilityResult result = compatibilityChecker.check(
                    request.compatibilityMode(), oldSchema, request.schemaDefinition());
            if (!result.compatible()) {
                throw new BusinessRuleViolationException(
                        "Schema is not " + request.compatibilityMode() + " compatible with version "
                                + latest.get().getVersionNumber() + ": " + String.join("; ", result.violations()));
            }
        }

        SchemaVersion schemaVersion = new SchemaVersion();
        schemaVersion.setDataset(dataset);
        schemaVersion.setVersionNumber(latest.map(v -> v.getVersionNumber() + 1).orElse(1));
        schemaVersion.setSchemaDefinitionJson(serialize(request.schemaDefinition()));
        schemaVersion.setCompatibilityMode(request.compatibilityMode());

        SchemaVersion saved = schemaVersionRepository.save(schemaVersion);
        outboxEventPublisher.enqueue(AggregateType.SCHEMA, dataset.getId(), "SCHEMA_REGISTERED", Map.of(
                "datasetId", dataset.getId(),
                "versionNumber", saved.getVersionNumber(),
                "compatibilityMode", saved.getCompatibilityMode()
        ));
        return toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SchemaVersionResponse> getHistory(UUID datasetId) {
        getDatasetOrThrow(datasetId);
        return schemaVersionRepository.findByDatasetIdOrderByVersionNumberAsc(datasetId)
                .stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public SchemaVersionResponse getVersion(UUID datasetId, int versionNumber) {
        getDatasetOrThrow(datasetId);
        return schemaVersionRepository.findByDatasetIdAndVersionNumber(datasetId, versionNumber)
                .map(this::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Schema version " + versionNumber + " not found for dataset " + datasetId));
    }

    @Override
    @Transactional(readOnly = true)
    public SchemaVersionResponse getLatest(UUID datasetId) {
        getDatasetOrThrow(datasetId);
        return schemaVersionRepository.findFirstByDatasetIdOrderByVersionNumberDesc(datasetId)
                .map(this::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("No schema registered for dataset " + datasetId));
    }

    @Override
    @Transactional(readOnly = true)
    public CompatibilityResult checkCompatibility(UUID datasetId, CompatibilityCheckRequest request) {
        getDatasetOrThrow(datasetId);
        Optional<SchemaVersion> latest = schemaVersionRepository.findFirstByDatasetIdOrderByVersionNumberDesc(datasetId);
        SchemaDefinition oldSchema = latest.map(v -> deserialize(v.getSchemaDefinitionJson()))
                .orElse(new SchemaDefinition(List.of()));
        return compatibilityChecker.check(request.compatibilityMode(), oldSchema, request.schemaDefinition());
    }

    private Dataset getDatasetOrThrow(UUID datasetId) {
        return datasetRepository.findById(datasetId)
                .orElseThrow(() -> ResourceNotFoundException.of("Dataset", datasetId));
    }

    private SchemaVersionResponse toResponse(SchemaVersion schemaVersion) {
        return new SchemaVersionResponse(
                schemaVersion.getId(),
                schemaVersion.getDataset().getId(),
                schemaVersion.getVersionNumber(),
                deserialize(schemaVersion.getSchemaDefinitionJson()),
                schemaVersion.getCompatibilityMode(),
                schemaVersion.getCreatedAt());
    }

    private String serialize(SchemaDefinition schemaDefinition) {
        try {
            return objectMapper.writeValueAsString(schemaDefinition);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize schema definition", e);
        }
    }

    private SchemaDefinition deserialize(String json) {
        try {
            return objectMapper.readValue(json, SchemaDefinition.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to deserialize stored schema definition", e);
        }
    }
}
