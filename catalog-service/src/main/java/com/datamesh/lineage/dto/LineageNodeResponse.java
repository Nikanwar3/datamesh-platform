package com.datamesh.lineage.dto;

import java.util.UUID;

public record LineageNodeResponse(
        UUID datasetId,
        String namespace,
        String name,
        int depth
) {
}
