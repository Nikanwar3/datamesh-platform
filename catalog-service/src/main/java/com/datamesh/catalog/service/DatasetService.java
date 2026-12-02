package com.datamesh.catalog.service;

import com.datamesh.catalog.domain.LifecycleStage;
import com.datamesh.catalog.dto.DatasetCreateRequest;
import com.datamesh.catalog.dto.DatasetResponse;
import com.datamesh.catalog.dto.DatasetUpdateRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface DatasetService {

    DatasetResponse create(DatasetCreateRequest request);

    DatasetResponse update(UUID id, DatasetUpdateRequest request);

    void delete(UUID id);

    DatasetResponse getById(UUID id);

    Page<DatasetResponse> search(DatasetSearchParams params, Pageable pageable);

    DatasetResponse updateLifecycleStage(UUID id, LifecycleStage stage);

    DatasetResponse publish(UUID id);

    DatasetResponse unpublish(UUID id);
}
