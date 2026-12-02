package com.datamesh.schema.service;

import com.datamesh.schema.dto.CompatibilityCheckRequest;
import com.datamesh.schema.dto.CompatibilityResult;
import com.datamesh.schema.dto.SchemaRegisterRequest;
import com.datamesh.schema.dto.SchemaVersionResponse;

import java.util.List;
import java.util.UUID;

public interface SchemaService {

    SchemaVersionResponse registerSchema(UUID datasetId, SchemaRegisterRequest request);

    List<SchemaVersionResponse> getHistory(UUID datasetId);

    SchemaVersionResponse getVersion(UUID datasetId, int versionNumber);

    SchemaVersionResponse getLatest(UUID datasetId);

    CompatibilityResult checkCompatibility(UUID datasetId, CompatibilityCheckRequest request);
}
