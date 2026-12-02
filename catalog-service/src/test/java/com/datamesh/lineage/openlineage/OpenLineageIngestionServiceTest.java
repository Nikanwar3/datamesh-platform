package com.datamesh.lineage.openlineage;

import com.datamesh.catalog.domain.Dataset;
import com.datamesh.catalog.repository.DatasetRepository;
import com.datamesh.lineage.service.LineageService;
import com.datamesh.pipeline.domain.PipelineRun;
import com.datamesh.pipeline.domain.RunState;
import com.datamesh.pipeline.service.PipelineRunService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OpenLineageIngestionServiceTest {

    @Mock
    private PipelineRunService pipelineRunService;

    @Mock
    private LineageService lineageService;

    @Mock
    private DatasetRepository datasetRepository;

    private OpenLineageIngestionService ingestionService;

    @BeforeEach
    void setUp() {
        ingestionService = new OpenLineageIngestionService(pipelineRunService, lineageService, datasetRepository);
    }

    private Dataset dataset(UUID id, String namespace, String name) {
        Dataset dataset = new Dataset();
        dataset.setId(id);
        dataset.setNamespace(namespace);
        dataset.setName(name);
        return dataset;
    }

    @Test
    void ingest_whenUnsupportedEventType_throwsIllegalArgument() {
        OpenLineageEventRequest event = new OpenLineageEventRequest(
                "UNKNOWN", Instant.now(),
                new OpenLineageEventRequest.RunRef(UUID.randomUUID()),
                new OpenLineageEventRequest.JobRef("ns", "job"), List.of(), List.of());

        assertThatThrownBy(() -> ingestionService.ingest(event))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void ingest_startEvent_recordsRunButDerivesNoLineage() {
        OpenLineageEventRequest event = new OpenLineageEventRequest(
                "START", Instant.now(),
                new OpenLineageEventRequest.RunRef(UUID.randomUUID()),
                new OpenLineageEventRequest.JobRef("ns", "job"),
                List.of(new OpenLineageEventRequest.DatasetRef("ns", "in")),
                List.of(new OpenLineageEventRequest.DatasetRef("ns", "out")));

        ingestionService.ingest(event);

        verify(pipelineRunService).recordEvent(eq("ns"), eq("job"), any(UUID.class), eq(RunState.STARTED), any(), eq(null));
        verify(lineageService, never()).ensureEdge(any(), any(), any());
    }

    @Test
    void ingest_completeEvent_derivesEdgeWhenBothDatasetsAreCataloged() {
        UUID inId = UUID.randomUUID();
        UUID outId = UUID.randomUUID();
        when(datasetRepository.findByNamespaceAndName("ns", "in")).thenReturn(Optional.of(dataset(inId, "ns", "in")));
        when(datasetRepository.findByNamespaceAndName("ns", "out")).thenReturn(Optional.of(dataset(outId, "ns", "out")));

        OpenLineageEventRequest event = new OpenLineageEventRequest(
                "COMPLETE", Instant.now(),
                new OpenLineageEventRequest.RunRef(UUID.randomUUID()),
                new OpenLineageEventRequest.JobRef("ns", "etl-job"),
                List.of(new OpenLineageEventRequest.DatasetRef("ns", "in")),
                List.of(new OpenLineageEventRequest.DatasetRef("ns", "out")));

        ingestionService.ingest(event);

        ArgumentCaptor<UUID> sourceCaptor = ArgumentCaptor.forClass(UUID.class);
        ArgumentCaptor<UUID> targetCaptor = ArgumentCaptor.forClass(UUID.class);
        verify(lineageService).ensureEdge(sourceCaptor.capture(), targetCaptor.capture(), eq("etl-job"));
        assertThat(sourceCaptor.getValue()).isEqualTo(inId);
        assertThat(targetCaptor.getValue()).isEqualTo(outId);
    }

    @Test
    void ingest_completeEvent_skipsEdgeWhenDatasetNotCataloged() {
        when(datasetRepository.findByNamespaceAndName("ns", "in")).thenReturn(Optional.empty());

        OpenLineageEventRequest event = new OpenLineageEventRequest(
                "COMPLETE", Instant.now(),
                new OpenLineageEventRequest.RunRef(UUID.randomUUID()),
                new OpenLineageEventRequest.JobRef("ns", "etl-job"),
                List.of(new OpenLineageEventRequest.DatasetRef("ns", "in")),
                List.of(new OpenLineageEventRequest.DatasetRef("ns", "out")));

        ingestionService.ingest(event);

        verify(lineageService, never()).ensureEdge(any(), any(), any());
    }
}
