package com.datamesh.lineage.service;

import com.datamesh.catalog.domain.Dataset;
import com.datamesh.catalog.repository.DatasetRepository;
import com.datamesh.common.exception.BusinessRuleViolationException;
import com.datamesh.common.exception.DuplicateResourceException;
import com.datamesh.common.exception.ResourceNotFoundException;
import com.datamesh.events.outbox.domain.AggregateType;
import com.datamesh.events.outbox.service.OutboxEventPublisher;
import com.datamesh.lineage.domain.LineageEdge;
import com.datamesh.lineage.dto.LineageEdgeCreateRequest;
import com.datamesh.lineage.dto.LineageEdgeResponse;
import com.datamesh.lineage.dto.LineageNodeResponse;
import com.datamesh.lineage.repository.LineageEdgeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

@Service
@RequiredArgsConstructor
@Transactional
public class LineageServiceImpl implements LineageService {

    private final LineageEdgeRepository lineageEdgeRepository;
    private final DatasetRepository datasetRepository;
    private final OutboxEventPublisher outboxEventPublisher;

    @Override
    public LineageEdgeResponse createEdge(LineageEdgeCreateRequest request) {
        if (request.sourceDatasetId().equals(request.targetDatasetId())) {
            throw new BusinessRuleViolationException("A dataset cannot be its own lineage source");
        }
        if (lineageEdgeRepository.existsBySourceDatasetIdAndTargetDatasetId(
                request.sourceDatasetId(), request.targetDatasetId())) {
            throw new DuplicateResourceException("Lineage edge already exists between these datasets");
        }

        Dataset source = getDatasetOrThrow(request.sourceDatasetId());
        Dataset target = getDatasetOrThrow(request.targetDatasetId());
        rejectIfCyclic(request.sourceDatasetId(), request.targetDatasetId());

        LineageEdge edge = new LineageEdge();
        edge.setSourceDataset(source);
        edge.setTargetDataset(target);
        edge.setJobName(request.jobName());

        LineageEdge saved = lineageEdgeRepository.save(edge);
        publishEdgeEvent(saved);
        return toResponse(saved);
    }

    @Override
    public boolean ensureEdge(UUID sourceDatasetId, UUID targetDatasetId, String jobName) {
        if (sourceDatasetId.equals(targetDatasetId)) {
            return false;
        }
        if (lineageEdgeRepository.existsBySourceDatasetIdAndTargetDatasetId(sourceDatasetId, targetDatasetId)) {
            return false;
        }
        if (wouldCreateCycle(sourceDatasetId, targetDatasetId)) {
            return false;
        }
        Dataset source = getDatasetOrThrow(sourceDatasetId);
        Dataset target = getDatasetOrThrow(targetDatasetId);

        LineageEdge edge = new LineageEdge();
        edge.setSourceDataset(source);
        edge.setTargetDataset(target);
        edge.setJobName(jobName);
        LineageEdge saved = lineageEdgeRepository.save(edge);
        publishEdgeEvent(saved);
        return true;
    }

    @Override
    public void deleteEdge(UUID edgeId) {
        if (!lineageEdgeRepository.existsById(edgeId)) {
            throw ResourceNotFoundException.of("LineageEdge", edgeId);
        }
        lineageEdgeRepository.deleteById(edgeId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<LineageNodeResponse> getUpstream(UUID datasetId, boolean transitive) {
        getDatasetOrThrow(datasetId);
        return traverse(datasetId, transitive, this::parentsOf);
    }

    @Override
    @Transactional(readOnly = true)
    public List<LineageNodeResponse> getDownstream(UUID datasetId, boolean transitive) {
        getDatasetOrThrow(datasetId);
        return traverse(datasetId, transitive, this::childrenOf);
    }

    /**
     * Breadth-first traversal of the lineage DAG starting from {@code datasetId}.
     * {@code neighborsOf} yields parents (upstream) or children (downstream) of a given node.
     */
    private List<LineageNodeResponse> traverse(UUID startId, boolean transitive,
                                                Function<UUID, List<Dataset>> neighborsOf) {
        List<LineageNodeResponse> result = new ArrayList<>();
        Set<UUID> visited = new HashSet<>();
        visited.add(startId);
        Deque<UUID> frontier = new ArrayDeque<>(List.of(startId));
        int depth = 0;

        while (!frontier.isEmpty()) {
            depth++;
            Deque<UUID> nextFrontier = new ArrayDeque<>();
            for (UUID current : frontier) {
                for (Dataset neighbor : neighborsOf.apply(current)) {
                    if (visited.add(neighbor.getId())) {
                        result.add(new LineageNodeResponse(
                                neighbor.getId(), neighbor.getNamespace(), neighbor.getName(), depth));
                        nextFrontier.add(neighbor.getId());
                    }
                }
            }
            frontier = nextFrontier;
            if (!transitive) {
                break;
            }
        }
        return result;
    }

    private List<Dataset> parentsOf(UUID datasetId) {
        return lineageEdgeRepository.findByTargetDatasetId(datasetId).stream()
                .map(LineageEdge::getSourceDataset)
                .toList();
    }

    private List<Dataset> childrenOf(UUID datasetId) {
        return lineageEdgeRepository.findBySourceDatasetId(datasetId).stream()
                .map(LineageEdge::getTargetDataset)
                .toList();
    }

    private void rejectIfCyclic(UUID sourceDatasetId, UUID targetDatasetId) {
        if (wouldCreateCycle(sourceDatasetId, targetDatasetId)) {
            throw new BusinessRuleViolationException(
                    "Adding edge " + sourceDatasetId + " -> " + targetDatasetId
                            + " would introduce a circular dependency");
        }
    }

    /**
     * Adding source-&gt;target creates a cycle exactly when target can already (transitively) reach source,
     * i.e. source is a downstream descendant of target.
     */
    private boolean wouldCreateCycle(UUID sourceDatasetId, UUID targetDatasetId) {
        Set<UUID> visited = new HashSet<>();
        Deque<UUID> queue = new ArrayDeque<>(List.of(targetDatasetId));
        visited.add(targetDatasetId);

        while (!queue.isEmpty()) {
            UUID current = queue.poll();
            if (current.equals(sourceDatasetId)) {
                return true;
            }
            for (Dataset child : childrenOf(current)) {
                if (visited.add(child.getId())) {
                    queue.add(child.getId());
                }
            }
        }
        return false;
    }

    private Dataset getDatasetOrThrow(UUID datasetId) {
        return datasetRepository.findById(datasetId)
                .orElseThrow(() -> ResourceNotFoundException.of("Dataset", datasetId));
    }

    private void publishEdgeEvent(LineageEdge edge) {
        outboxEventPublisher.enqueue(AggregateType.LINEAGE, edge.getId(), "LINEAGE_EDGE_CREATED", Map.of(
                "sourceDatasetId", edge.getSourceDataset().getId(),
                "targetDatasetId", edge.getTargetDataset().getId(),
                "jobName", edge.getJobName() == null ? "" : edge.getJobName()
        ));
    }

    private LineageEdgeResponse toResponse(LineageEdge edge) {
        return new LineageEdgeResponse(
                edge.getId(),
                edge.getSourceDataset().getId(),
                edge.getSourceDataset().getNamespace() + "." + edge.getSourceDataset().getName(),
                edge.getTargetDataset().getId(),
                edge.getTargetDataset().getNamespace() + "." + edge.getTargetDataset().getName(),
                edge.getJobName(),
                edge.getCreatedAt());
    }
}
