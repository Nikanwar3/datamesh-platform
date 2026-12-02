package com.datamesh.catalog.controller;

import com.datamesh.catalog.domain.LifecycleStage;
import com.datamesh.catalog.domain.PublishingStatus;
import com.datamesh.catalog.dto.DatasetCreateRequest;
import com.datamesh.catalog.dto.DatasetResponse;
import com.datamesh.catalog.dto.DatasetUpdateRequest;
import com.datamesh.catalog.dto.LifecycleUpdateRequest;
import com.datamesh.catalog.service.DatasetSearchParams;
import com.datamesh.catalog.service.DatasetService;
import com.datamesh.common.web.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/datasets")
@RequiredArgsConstructor
@Tag(name = "Datasets", description = "Dataset catalog registration, discovery and lifecycle management")
public class DatasetController {

    private final DatasetService datasetService;

    @PostMapping
    @Operation(summary = "Register a new dataset")
    public ResponseEntity<DatasetResponse> create(@Valid @RequestBody DatasetCreateRequest request) {
        DatasetResponse created = datasetService.create(request);
        return ResponseEntity.created(URI.create("/api/v1/datasets/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update dataset metadata, owners and tags")
    public ResponseEntity<DatasetResponse> update(@PathVariable UUID id,
                                                   @Valid @RequestBody DatasetUpdateRequest request) {
        return ResponseEntity.ok(datasetService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a dataset")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        datasetService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a dataset by id")
    public ResponseEntity<DatasetResponse> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(datasetService.getById(id));
    }

    @GetMapping
    @Operation(summary = "Search and discover datasets with pagination, filtering and sorting")
    public ResponseEntity<PageResponse<DatasetResponse>> search(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String namespace,
            @RequestParam(required = false) String ownerEmail,
            @RequestParam(required = false) String tag,
            @RequestParam(required = false) LifecycleStage lifecycleStage,
            @RequestParam(required = false) PublishingStatus publishingStatus,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        DatasetSearchParams params = new DatasetSearchParams(
                query, namespace, ownerEmail, tag, lifecycleStage, publishingStatus);
        return ResponseEntity.ok(PageResponse.from(datasetService.search(params, pageable)));
    }

    @PatchMapping("/{id}/lifecycle")
    @Operation(summary = "Transition a dataset's lifecycle stage")
    public ResponseEntity<DatasetResponse> updateLifecycle(@PathVariable UUID id,
                                                            @Valid @RequestBody LifecycleUpdateRequest request) {
        return ResponseEntity.ok(datasetService.updateLifecycleStage(id, request.lifecycleStage()));
    }

    @PostMapping("/{id}/publish")
    @Operation(summary = "Publish a dataset (requires ACTIVE lifecycle stage)")
    public ResponseEntity<DatasetResponse> publish(@PathVariable UUID id) {
        return ResponseEntity.ok(datasetService.publish(id));
    }

    @PostMapping("/{id}/unpublish")
    @Operation(summary = "Unpublish a dataset")
    public ResponseEntity<DatasetResponse> unpublish(@PathVariable UUID id) {
        return ResponseEntity.ok(datasetService.unpublish(id));
    }
}
