package com.datamesh.catalog.service;

import com.datamesh.catalog.domain.LifecycleStage;
import com.datamesh.catalog.domain.PublishingStatus;

public record DatasetSearchParams(
        String query,
        String namespace,
        String ownerEmail,
        String tag,
        LifecycleStage lifecycleStage,
        PublishingStatus publishingStatus
) {
}
