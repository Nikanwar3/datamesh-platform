package com.datamesh.lineage.openlineage;

import com.datamesh.catalog.domain.Dataset;
import com.datamesh.catalog.repository.DatasetRepository;
import com.datamesh.lineage.service.LineageService;
import com.datamesh.pipeline.domain.RunState;
import com.datamesh.pipeline.service.PipelineRunService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class OpenLineageIngestionService {

    private static final Map<String, RunState> EVENT_TYPE_TO_STATE = Map.of(
            "START", RunState.STARTED,
            "RUNNING", RunState.RUNNING,
            "COMPLETE", RunState.COMPLETED,
            "FAIL", RunState.FAILED,
            "ABORT", RunState.ABORTED
    );

    private final PipelineRunService pipelineRunService;
    private final LineageService lineageService;
    private final DatasetRepository datasetRepository;

    public void ingest(OpenLineageEventRequest event) {
        RunState state = EVENT_TYPE_TO_STATE.get(event.eventType().toUpperCase());
        if (state == null) {
            throw new IllegalArgumentException("Unsupported OpenLineage eventType: " + event.eventType());
        }

        pipelineRunService.recordEvent(event.job().namespace(), event.job().name(), event.run().runId(),
                state, event.eventTime(), null);

        if (state == RunState.COMPLETED) {
            deriveLineageEdges(event);
        }
    }

    private void deriveLineageEdges(OpenLineageEventRequest event) {
        List<OpenLineageEventRequest.DatasetRef> inputs = event.inputs() == null ? List.of() : event.inputs();
        List<OpenLineageEventRequest.DatasetRef> outputs = event.outputs() == null ? List.of() : event.outputs();

        for (OpenLineageEventRequest.DatasetRef input : inputs) {
            Optional<Dataset> source = datasetRepository.findByNamespaceAndName(input.namespace(), input.name());
            if (source.isEmpty()) {
                log.info("OpenLineage input dataset {}.{} is not cataloged; skipping lineage edge",
                        input.namespace(), input.name());
                continue;
            }
            for (OpenLineageEventRequest.DatasetRef output : outputs) {
                Optional<Dataset> target = datasetRepository.findByNamespaceAndName(output.namespace(), output.name());
                if (target.isEmpty()) {
                    log.info("OpenLineage output dataset {}.{} is not cataloged; skipping lineage edge",
                            output.namespace(), output.name());
                    continue;
                }
                lineageService.ensureEdge(source.get().getId(), target.get().getId(), event.job().name());
            }
        }
    }
}
