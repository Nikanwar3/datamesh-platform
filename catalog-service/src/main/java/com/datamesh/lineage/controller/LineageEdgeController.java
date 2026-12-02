package com.datamesh.lineage.controller;

import com.datamesh.lineage.dto.LineageEdgeCreateRequest;
import com.datamesh.lineage.dto.LineageEdgeResponse;
import com.datamesh.lineage.service.LineageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/lineage/edges")
@RequiredArgsConstructor
@Tag(name = "Lineage Edges", description = "Manual registration of source -> target dataset dependencies")
public class LineageEdgeController {

    private final LineageService lineageService;

    @PostMapping
    @Operation(summary = "Create a lineage edge between two datasets (rejected if it would form a cycle)")
    public ResponseEntity<LineageEdgeResponse> create(@Valid @RequestBody LineageEdgeCreateRequest request) {
        LineageEdgeResponse created = lineageService.createEdge(request);
        return ResponseEntity.created(URI.create("/api/v1/lineage/edges/" + created.id())).body(created);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a lineage edge")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        lineageService.deleteEdge(id);
        return ResponseEntity.noContent().build();
    }
}
