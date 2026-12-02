package com.datamesh.quality.controller;

import com.datamesh.quality.dto.QualityResultResponse;
import com.datamesh.quality.dto.QualityRuleCreateRequest;
import com.datamesh.quality.dto.QualityRuleResponse;
import com.datamesh.quality.dto.QualityValidationRequest;
import com.datamesh.quality.service.QualityService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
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
@RequestMapping("/api/v1/datasets/{datasetId}/quality")
@RequiredArgsConstructor
@Tag(name = "Data Quality", description = "Quality rule configuration, batch validation and results, gating dataset publishing")
public class QualityController {

    private final QualityService qualityService;

    @PostMapping("/rules")
    @Operation(summary = "Register a quality rule for a dataset")
    public ResponseEntity<QualityRuleResponse> createRule(@PathVariable UUID datasetId,
                                                           @Valid @RequestBody QualityRuleCreateRequest request) {
        QualityRuleResponse created = qualityService.createRule(datasetId, request);
        return ResponseEntity.created(URI.create(
                "/api/v1/datasets/" + datasetId + "/quality/rules/" + created.id())).body(created);
    }

    @GetMapping("/rules")
    @Operation(summary = "List quality rules registered for a dataset")
    public ResponseEntity<List<QualityRuleResponse>> listRules(@PathVariable UUID datasetId) {
        return ResponseEntity.ok(qualityService.listRules(datasetId));
    }

    @DeleteMapping("/rules/{ruleId}")
    @Operation(summary = "Delete a quality rule")
    public ResponseEntity<Void> deleteRule(@PathVariable UUID datasetId, @PathVariable UUID ruleId) {
        qualityService.deleteRule(datasetId, ruleId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/validate")
    @Operation(summary = "Validate a batch of records against all registered rules, persisting one result per rule")
    public ResponseEntity<List<QualityResultResponse>> validate(@PathVariable UUID datasetId,
                                                                 @Valid @RequestBody QualityValidationRequest request) {
        return ResponseEntity.ok(qualityService.validate(datasetId, request));
    }

    @GetMapping("/results")
    @Operation(summary = "Get quality validation result history for a dataset, most recent first")
    public ResponseEntity<List<QualityResultResponse>> results(@PathVariable UUID datasetId) {
        return ResponseEntity.ok(qualityService.getResults(datasetId));
    }
}
