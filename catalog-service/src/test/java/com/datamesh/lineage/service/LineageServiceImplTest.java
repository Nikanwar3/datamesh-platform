package com.datamesh.lineage.service;

import com.datamesh.catalog.domain.Dataset;
import com.datamesh.catalog.repository.DatasetRepository;
import com.datamesh.common.exception.BusinessRuleViolationException;
import com.datamesh.common.exception.DuplicateResourceException;
import com.datamesh.events.outbox.service.OutboxEventPublisher;
import com.datamesh.lineage.domain.LineageEdge;
import com.datamesh.lineage.dto.LineageEdgeCreateRequest;
import com.datamesh.lineage.dto.LineageEdgeResponse;
import com.datamesh.lineage.dto.LineageNodeResponse;
import com.datamesh.lineage.repository.LineageEdgeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LineageServiceImplTest {

    @Mock
    private LineageEdgeRepository lineageEdgeRepository;

    @Mock
    private DatasetRepository datasetRepository;

    @Mock
    private OutboxEventPublisher outboxEventPublisher;

    private LineageService lineageService;

    @BeforeEach
    void setUp() {
        lineageService = new LineageServiceImpl(lineageEdgeRepository, datasetRepository, outboxEventPublisher);
    }

    private Dataset dataset(UUID id, String namespace, String name) {
        Dataset dataset = new Dataset();
        dataset.setId(id);
        dataset.setNamespace(namespace);
        dataset.setName(name);
        return dataset;
    }

    private LineageEdge edge(Dataset source, Dataset target) {
        LineageEdge edge = new LineageEdge();
        edge.setSourceDataset(source);
        edge.setTargetDataset(target);
        return edge;
    }

    @Test
    void createEdge_rejectsSelfLoop() {
        UUID id = UUID.randomUUID();
        LineageEdgeCreateRequest request = new LineageEdgeCreateRequest(id, id, "job");

        assertThatThrownBy(() -> lineageService.createEdge(request))
                .isInstanceOf(BusinessRuleViolationException.class);
    }

    @Test
    void createEdge_whenEdgeAlreadyExists_throwsDuplicate() {
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        when(lineageEdgeRepository.existsBySourceDatasetIdAndTargetDatasetId(a, b)).thenReturn(true);

        assertThatThrownBy(() -> lineageService.createEdge(new LineageEdgeCreateRequest(a, b, "job")))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void createEdge_whenWouldFormCycle_isRejected() {
        Dataset a = dataset(UUID.randomUUID(), "ns", "a");
        Dataset b = dataset(UUID.randomUUID(), "ns", "b");

        // Existing edge A -> B. Attempting B -> A must be rejected as cyclic.
        when(lineageEdgeRepository.existsBySourceDatasetIdAndTargetDatasetId(b.getId(), a.getId())).thenReturn(false);
        when(datasetRepository.findById(b.getId())).thenReturn(Optional.of(b));
        when(datasetRepository.findById(a.getId())).thenReturn(Optional.of(a));
        when(lineageEdgeRepository.findBySourceDatasetId(a.getId())).thenReturn(List.of(edge(a, b)));

        assertThatThrownBy(() -> lineageService.createEdge(new LineageEdgeCreateRequest(b.getId(), a.getId(), "job")))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessageContaining("circular");
    }

    @Test
    void createEdge_whenAcyclic_persistsEdge() {
        Dataset a = dataset(UUID.randomUUID(), "ns", "a");
        Dataset b = dataset(UUID.randomUUID(), "ns", "b");

        when(lineageEdgeRepository.existsBySourceDatasetIdAndTargetDatasetId(a.getId(), b.getId())).thenReturn(false);
        when(datasetRepository.findById(a.getId())).thenReturn(Optional.of(a));
        when(datasetRepository.findById(b.getId())).thenReturn(Optional.of(b));
        when(lineageEdgeRepository.findBySourceDatasetId(b.getId())).thenReturn(List.of());
        when(lineageEdgeRepository.save(any(LineageEdge.class))).thenAnswer(inv -> inv.getArgument(0));

        LineageEdgeResponse response = lineageService.createEdge(new LineageEdgeCreateRequest(a.getId(), b.getId(), "etl-job"));

        assertThat(response.sourceDatasetId()).isEqualTo(a.getId());
        assertThat(response.targetDatasetId()).isEqualTo(b.getId());
    }

    @Test
    void getUpstream_direct_returnsOnlyImmediateParents() {
        Dataset raw = dataset(UUID.randomUUID(), "ns", "raw");
        Dataset staged = dataset(UUID.randomUUID(), "ns", "staged");
        Dataset curated = dataset(UUID.randomUUID(), "ns", "curated");

        when(datasetRepository.findById(curated.getId())).thenReturn(Optional.of(curated));
        when(lineageEdgeRepository.findByTargetDatasetId(curated.getId())).thenReturn(List.of(edge(staged, curated)));

        List<LineageNodeResponse> upstream = lineageService.getUpstream(curated.getId(), false);

        assertThat(upstream).extracting(LineageNodeResponse::name).containsExactly("staged");
    }

    @Test
    void getUpstream_transitive_returnsAllAncestorsWithIncreasingDepth() {
        Dataset raw = dataset(UUID.randomUUID(), "ns", "raw");
        Dataset staged = dataset(UUID.randomUUID(), "ns", "staged");
        Dataset curated = dataset(UUID.randomUUID(), "ns", "curated");

        when(datasetRepository.findById(curated.getId())).thenReturn(Optional.of(curated));
        when(lineageEdgeRepository.findByTargetDatasetId(curated.getId())).thenReturn(List.of(edge(staged, curated)));
        when(lineageEdgeRepository.findByTargetDatasetId(staged.getId())).thenReturn(List.of(edge(raw, staged)));
        when(lineageEdgeRepository.findByTargetDatasetId(raw.getId())).thenReturn(List.of());

        List<LineageNodeResponse> upstream = lineageService.getUpstream(curated.getId(), true);

        assertThat(upstream).hasSize(2);
        assertThat(upstream.get(0).name()).isEqualTo("staged");
        assertThat(upstream.get(0).depth()).isEqualTo(1);
        assertThat(upstream.get(1).name()).isEqualTo("raw");
        assertThat(upstream.get(1).depth()).isEqualTo(2);
    }

    @Test
    void ensureEdge_whenAlreadyExists_returnsFalseWithoutSaving() {
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        when(lineageEdgeRepository.existsBySourceDatasetIdAndTargetDatasetId(a, b)).thenReturn(true);

        boolean created = lineageService.ensureEdge(a, b, "job");

        assertThat(created).isFalse();
    }

    @Test
    void ensureEdge_whenWouldCycle_returnsFalseWithoutSaving() {
        Dataset a = dataset(UUID.randomUUID(), "ns", "a");
        Dataset b = dataset(UUID.randomUUID(), "ns", "b");

        when(lineageEdgeRepository.existsBySourceDatasetIdAndTargetDatasetId(b.getId(), a.getId())).thenReturn(false);
        when(lineageEdgeRepository.findBySourceDatasetId(a.getId())).thenReturn(List.of(edge(a, b)));

        boolean created = lineageService.ensureEdge(b.getId(), a.getId(), "job");

        assertThat(created).isFalse();
    }
}
