package com.datamesh.lineage.service;

import com.datamesh.lineage.dto.LineageEdgeCreateRequest;
import com.datamesh.lineage.dto.LineageEdgeResponse;
import com.datamesh.lineage.dto.LineageNodeResponse;

import java.util.List;
import java.util.UUID;

public interface LineageService {

    LineageEdgeResponse createEdge(LineageEdgeCreateRequest request);

    void deleteEdge(UUID edgeId);

    List<LineageNodeResponse> getUpstream(UUID datasetId, boolean transitive);

    List<LineageNodeResponse> getDownstream(UUID datasetId, boolean transitive);

    /**
     * Idempotently ensures an edge source-&gt;target exists, rejecting it if it would introduce a cycle.
     * Used by the OpenLineage event ingestion path, where the same run can be reported more than once.
     *
     * @return true if a new edge was created, false if it already existed
     */
    boolean ensureEdge(UUID sourceDatasetId, UUID targetDatasetId, String jobName);
}
