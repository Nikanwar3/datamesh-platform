package com.datamesh.lineage.openlineage;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/lineage/openlineage")
@RequiredArgsConstructor
@Tag(name = "OpenLineage Events", description = "Ingests OpenLineage-format run events to track pipeline execution and derive lineage edges")
public class OpenLineageEventController {

    private final OpenLineageIngestionService ingestionService;

    @PostMapping("/events")
    @Operation(summary = "Ingest an OpenLineage RunEvent")
    public ResponseEntity<Void> ingest(@Valid @RequestBody OpenLineageEventRequest event) {
        ingestionService.ingest(event);
        return ResponseEntity.accepted().build();
    }
}
