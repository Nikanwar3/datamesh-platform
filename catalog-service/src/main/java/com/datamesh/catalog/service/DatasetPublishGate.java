package com.datamesh.catalog.service;

import java.util.UUID;

/**
 * A port the catalog module calls before publishing a dataset. Implemented by the quality module
 * (see {@code com.datamesh.quality.service.QualityDatasetPublishGate}), keeping catalog free of a
 * direct dependency on quality internals.
 */
public interface DatasetPublishGate {

    /**
     * @throws com.datamesh.common.exception.BusinessRuleViolationException if a mandatory quality
     *         rule for this dataset has no passing result
     */
    void checkPublishable(UUID datasetId);
}
