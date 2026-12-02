package com.datamesh.pipeline.controller;

import com.datamesh.common.web.PageResponse;
import com.datamesh.pipeline.dto.PipelineRunResponse;
import com.datamesh.pipeline.service.PipelineRunService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/pipeline-runs")
@RequiredArgsConstructor
@Tag(name = "Pipeline Runs", description = "Pipeline execution tracking, captured via OpenLineage events")
public class PipelineRunController {

    private final PipelineRunService pipelineRunService;

    @GetMapping("/{id}")
    @Operation(summary = "Get a pipeline run by its internal id")
    public ResponseEntity<PipelineRunResponse> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(pipelineRunService.getById(id));
    }

    @GetMapping("/by-run-id/{runId}")
    @Operation(summary = "Get a pipeline run by its OpenLineage run id")
    public ResponseEntity<PipelineRunResponse> getByRunId(@PathVariable UUID runId) {
        return ResponseEntity.ok(pipelineRunService.getByRunId(runId));
    }

    @GetMapping
    @Operation(summary = "Search pipeline runs by job namespace and name")
    public ResponseEntity<PageResponse<PipelineRunResponse>> search(
            @RequestParam String jobNamespace,
            @RequestParam String jobName,
            @PageableDefault(size = 20, sort = "startedAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(PageResponse.from(pipelineRunService.search(jobNamespace, jobName, pageable)));
    }
}
