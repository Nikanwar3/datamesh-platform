package com.datamesh.lineage.controller;

import com.datamesh.lineage.dto.LineageNodeResponse;
import com.datamesh.lineage.service.LineageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/datasets/{datasetId}/lineage")
@RequiredArgsConstructor
@Tag(name = "Dataset Lineage", description = "Upstream and downstream dependency traversal over the lineage DAG")
public class DatasetLineageController {

    private final LineageService lineageService;

    @GetMapping("/upstream")
    @Operation(summary = "List upstream (source) datasets that this dataset depends on")
    public ResponseEntity<List<LineageNodeResponse>> upstream(
            @PathVariable UUID datasetId,
            @RequestParam(defaultValue = "false") boolean transitive) {
        return ResponseEntity.ok(lineageService.getUpstream(datasetId, transitive));
    }

    @GetMapping("/downstream")
    @Operation(summary = "List downstream datasets that depend on this dataset")
    public ResponseEntity<List<LineageNodeResponse>> downstream(
            @PathVariable UUID datasetId,
            @RequestParam(defaultValue = "false") boolean transitive) {
        return ResponseEntity.ok(lineageService.getDownstream(datasetId, transitive));
    }
}
