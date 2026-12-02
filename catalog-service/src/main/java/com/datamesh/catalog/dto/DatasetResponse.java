package com.datamesh.catalog.dto;

import com.datamesh.catalog.domain.LifecycleStage;
import com.datamesh.catalog.domain.PublishingStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record DatasetResponse(
        UUID id,
        String name,
        String namespace,
        String description,
        String storageLocation,
        LifecycleStage lifecycleStage,
        PublishingStatus publishingStatus,
        List<OwnerResponse> owners,
        List<String> tags,
        Instant createdAt,
        Instant updatedAt
) {
}
