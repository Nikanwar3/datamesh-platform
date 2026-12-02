package com.datamesh.schema.controller;

import com.datamesh.schema.dto.CompatibilityCheckRequest;
import com.datamesh.schema.dto.CompatibilityResult;
import com.datamesh.schema.dto.SchemaRegisterRequest;
import com.datamesh.schema.dto.SchemaVersionResponse;
import com.datamesh.schema.service.SchemaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/datasets/{datasetId}/schemas")
@RequiredArgsConstructor
@Tag(name = "Schema Registry", description = "Schema version registration, history and compatibility validation")
public class SchemaController {

    private final SchemaService schemaService;

    @PostMapping
    @Operation(summary = "Register a new schema version for a dataset")
    public ResponseEntity<SchemaVersionResponse> register(@PathVariable UUID datasetId,
                                                            @Valid @RequestBody SchemaRegisterRequest request) {
        SchemaVersionResponse created = schemaService.registerSchema(datasetId, request);
        return ResponseEntity.created(URI.create(
                "/api/v1/datasets/" + datasetId + "/schemas/" + created.versionNumber())).body(created);
    }

    @GetMapping
    @Operation(summary = "List the full schema version history for a dataset")
    public ResponseEntity<List<SchemaVersionResponse>> history(@PathVariable UUID datasetId) {
        return ResponseEntity.ok(schemaService.getHistory(datasetId));
    }

    @GetMapping("/latest")
    @Operation(summary = "Get the latest schema version for a dataset")
    public ResponseEntity<SchemaVersionResponse> latest(@PathVariable UUID datasetId) {
        return ResponseEntity.ok(schemaService.getLatest(datasetId));
    }

    @GetMapping("/{versionNumber}")
    @Operation(summary = "Get a specific schema version")
    public ResponseEntity<SchemaVersionResponse> version(@PathVariable UUID datasetId,
                                                          @PathVariable int versionNumber) {
        return ResponseEntity.ok(schemaService.getVersion(datasetId, versionNumber));
    }

    @PostMapping("/compatibility")
    @Operation(summary = "Validate a candidate schema against the latest version without registering it")
    public ResponseEntity<CompatibilityResult> checkCompatibility(@PathVariable UUID datasetId,
                                                                   @Valid @RequestBody CompatibilityCheckRequest request) {
        return ResponseEntity.ok(schemaService.checkCompatibility(datasetId, request));
    }
}
