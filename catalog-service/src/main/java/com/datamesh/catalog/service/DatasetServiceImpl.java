package com.datamesh.catalog.service;

import com.datamesh.catalog.domain.Dataset;
import com.datamesh.catalog.domain.DatasetOwner;
import com.datamesh.catalog.domain.DatasetTag;
import com.datamesh.catalog.domain.LifecycleStage;
import com.datamesh.catalog.domain.PublishingStatus;
import com.datamesh.catalog.dto.DatasetCreateRequest;
import com.datamesh.catalog.dto.DatasetResponse;
import com.datamesh.catalog.dto.DatasetUpdateRequest;
import com.datamesh.catalog.dto.OwnerRequest;
import com.datamesh.catalog.mapper.DatasetMapper;
import com.datamesh.catalog.repository.DatasetRepository;
import com.datamesh.catalog.specification.DatasetSpecifications;
import com.datamesh.common.exception.BusinessRuleViolationException;
import com.datamesh.common.exception.DuplicateResourceException;
import com.datamesh.common.exception.ResourceNotFoundException;
import com.datamesh.events.outbox.domain.AggregateType;
import com.datamesh.events.outbox.service.OutboxEventPublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class DatasetServiceImpl implements DatasetService {

    private final DatasetRepository datasetRepository;
    private final DatasetMapper datasetMapper;
    private final OutboxEventPublisher outboxEventPublisher;
    private final DatasetPublishGate publishGate;

    @Override
    public DatasetResponse create(DatasetCreateRequest request) {
        if (datasetRepository.existsByNamespaceAndName(request.namespace(), request.name())) {
            throw new DuplicateResourceException(
                    "Dataset already exists: " + request.namespace() + "." + request.name());
        }

        Dataset dataset = new Dataset();
        dataset.setName(request.name());
        dataset.setNamespace(request.namespace());
        dataset.setDescription(request.description());
        dataset.setStorageLocation(request.storageLocation());
        dataset.setLifecycleStage(LifecycleStage.DRAFT);
        dataset.setPublishingStatus(PublishingStatus.UNPUBLISHED);

        applyOwners(dataset, request.owners());
        applyTags(dataset, request.tags());

        Dataset saved = datasetRepository.save(dataset);
        publishEvent(saved, "DATASET_CREATED");
        return datasetMapper.toResponse(saved);
    }

    @Override
    @CacheEvict(value = "datasets", key = "#id")
    public DatasetResponse update(UUID id, DatasetUpdateRequest request) {
        Dataset dataset = getOrThrow(id);
        dataset.setDescription(request.description());
        dataset.setStorageLocation(request.storageLocation());

        dataset.clearOwners();
        applyOwners(dataset, request.owners());

        dataset.clearTags();
        applyTags(dataset, request.tags());

        Dataset saved = datasetRepository.save(dataset);
        publishEvent(saved, "DATASET_UPDATED");
        return datasetMapper.toResponse(saved);
    }

    @Override
    @CacheEvict(value = "datasets", key = "#id")
    public void delete(UUID id) {
        Dataset dataset = getOrThrow(id);
        datasetRepository.delete(dataset);
        publishEvent(dataset, "DATASET_DELETED");
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "datasets", key = "#id")
    public DatasetResponse getById(UUID id) {
        return datasetMapper.toResponse(getOrThrow(id));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<DatasetResponse> search(DatasetSearchParams params, Pageable pageable) {
        Specification<Dataset> spec = DatasetSpecifications.all(List.of(
                DatasetSpecifications.nameContains(params.query()),
                DatasetSpecifications.hasNamespace(params.namespace()),
                DatasetSpecifications.hasOwnerEmail(params.ownerEmail()),
                DatasetSpecifications.hasTag(params.tag()),
                DatasetSpecifications.hasLifecycleStage(params.lifecycleStage()),
                DatasetSpecifications.hasPublishingStatus(params.publishingStatus())
        ));
        Page<Dataset> page = datasetRepository.findAll(spec, pageable);
        return page.map(datasetMapper::toResponse);
    }

    @Override
    @CacheEvict(value = "datasets", key = "#id")
    public DatasetResponse updateLifecycleStage(UUID id, LifecycleStage stage) {
        Dataset dataset = getOrThrow(id);
        if (dataset.getLifecycleStage() == LifecycleStage.ARCHIVED) {
            throw new BusinessRuleViolationException("Archived datasets cannot change lifecycle stage");
        }
        dataset.setLifecycleStage(stage);
        if (stage == LifecycleStage.ARCHIVED) {
            dataset.setPublishingStatus(PublishingStatus.UNPUBLISHED);
        }
        Dataset saved = datasetRepository.save(dataset);
        publishEvent(saved, "DATASET_LIFECYCLE_CHANGED");
        return datasetMapper.toResponse(saved);
    }

    @Override
    @CacheEvict(value = "datasets", key = "#id")
    public DatasetResponse publish(UUID id) {
        Dataset dataset = getOrThrow(id);
        if (dataset.getLifecycleStage() != LifecycleStage.ACTIVE) {
            throw new BusinessRuleViolationException(
                    "Only datasets in ACTIVE lifecycle stage can be published, current stage: " + dataset.getLifecycleStage());
        }
        publishGate.checkPublishable(id);
        dataset.setPublishingStatus(PublishingStatus.PUBLISHED);
        Dataset saved = datasetRepository.save(dataset);
        publishEvent(saved, "DATASET_PUBLISHED");
        return datasetMapper.toResponse(saved);
    }

    @Override
    @CacheEvict(value = "datasets", key = "#id")
    public DatasetResponse unpublish(UUID id) {
        Dataset dataset = getOrThrow(id);
        dataset.setPublishingStatus(PublishingStatus.UNPUBLISHED);
        Dataset saved = datasetRepository.save(dataset);
        publishEvent(saved, "DATASET_UNPUBLISHED");
        return datasetMapper.toResponse(saved);
    }

    private Dataset getOrThrow(UUID id) {
        return datasetRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Dataset", id));
    }

    private void publishEvent(Dataset dataset, String eventType) {
        outboxEventPublisher.enqueue(AggregateType.DATASET, dataset.getId(), eventType, Map.of(
                "datasetId", dataset.getId(),
                "namespace", dataset.getNamespace(),
                "name", dataset.getName(),
                "lifecycleStage", dataset.getLifecycleStage(),
                "publishingStatus", dataset.getPublishingStatus()
        ));
    }

    private void applyOwners(Dataset dataset, List<OwnerRequest> owners) {
        for (OwnerRequest ownerRequest : owners) {
            DatasetOwner owner = new DatasetOwner();
            owner.setOwnerName(ownerRequest.ownerName());
            owner.setOwnerEmail(ownerRequest.ownerEmail());
            owner.setOwnerType(ownerRequest.ownerType());
            owner.setPrimary(ownerRequest.primary());
            dataset.addOwner(owner);
        }
    }

    private void applyTags(Dataset dataset, List<String> tags) {
        if (tags == null) {
            return;
        }
        tags.stream().distinct().forEach(tag -> dataset.addTag(new DatasetTag(tag)));
    }
}
