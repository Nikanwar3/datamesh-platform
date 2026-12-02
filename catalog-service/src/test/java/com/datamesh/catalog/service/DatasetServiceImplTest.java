package com.datamesh.catalog.service;

import com.datamesh.catalog.domain.Dataset;
import com.datamesh.catalog.domain.LifecycleStage;
import com.datamesh.catalog.domain.OwnerType;
import com.datamesh.catalog.domain.PublishingStatus;
import com.datamesh.catalog.dto.DatasetCreateRequest;
import com.datamesh.catalog.dto.DatasetResponse;
import com.datamesh.catalog.dto.OwnerRequest;
import com.datamesh.catalog.mapper.DatasetMapper;
import com.datamesh.common.exception.BusinessRuleViolationException;
import com.datamesh.common.exception.DuplicateResourceException;
import com.datamesh.common.exception.ResourceNotFoundException;
import com.datamesh.catalog.repository.DatasetRepository;
import com.datamesh.events.outbox.service.OutboxEventPublisher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DatasetServiceImplTest {

    @Mock
    private DatasetRepository datasetRepository;

    @Mock
    private OutboxEventPublisher outboxEventPublisher;

    @Mock
    private DatasetPublishGate publishGate;

    private DatasetService datasetService;

    @BeforeEach
    void setUp() {
        DatasetMapper mapper = Mappers.getMapper(DatasetMapper.class);
        datasetService = new DatasetServiceImpl(datasetRepository, mapper, outboxEventPublisher, publishGate);
    }

    private DatasetCreateRequest sampleRequest() {
        return new DatasetCreateRequest(
                "orders",
                "commerce",
                "Order transactions",
                "s3://datamesh/commerce/orders",
                List.of(new OwnerRequest("Ada Lovelace", "ada@datamesh.io", OwnerType.INDIVIDUAL, true)),
                List.of("pii", "critical")
        );
    }

    @Test
    void create_whenNamespaceAndNameUnique_persistsDatasetWithOwnersAndTags() {
        when(datasetRepository.existsByNamespaceAndName("commerce", "orders")).thenReturn(false);
        when(datasetRepository.save(any(Dataset.class))).thenAnswer(invocation -> {
            Dataset saved = invocation.getArgument(0);
            saved.setId(UUID.randomUUID());
            return saved;
        });

        DatasetResponse response = datasetService.create(sampleRequest());

        assertThat(response.name()).isEqualTo("orders");
        assertThat(response.namespace()).isEqualTo("commerce");
        assertThat(response.lifecycleStage()).isEqualTo(LifecycleStage.DRAFT);
        assertThat(response.publishingStatus()).isEqualTo(PublishingStatus.UNPUBLISHED);
        assertThat(response.owners()).hasSize(1);
        assertThat(response.tags()).containsExactlyInAnyOrder("pii", "critical");

        ArgumentCaptor<Dataset> captor = ArgumentCaptor.forClass(Dataset.class);
        verify(datasetRepository).save(captor.capture());
        assertThat(captor.getValue().getOwners()).hasSize(1);
        assertThat(captor.getValue().getTags()).hasSize(2);
    }

    @Test
    void create_whenDatasetAlreadyExists_throwsDuplicateResourceException() {
        when(datasetRepository.existsByNamespaceAndName("commerce", "orders")).thenReturn(true);

        assertThatThrownBy(() -> datasetService.create(sampleRequest()))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("commerce.orders");
    }

    @Test
    void getById_whenDatasetMissing_throwsResourceNotFoundException() {
        UUID id = UUID.randomUUID();
        when(datasetRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> datasetService.getById(id))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void publish_whenLifecycleIsNotActive_throwsBusinessRuleViolationException() {
        Dataset dataset = new Dataset();
        dataset.setLifecycleStage(LifecycleStage.DRAFT);
        UUID id = UUID.randomUUID();
        when(datasetRepository.findById(id)).thenReturn(Optional.of(dataset));

        assertThatThrownBy(() -> datasetService.publish(id))
                .isInstanceOf(BusinessRuleViolationException.class);
    }

    @Test
    void publish_whenLifecycleIsActive_marksDatasetPublished() {
        Dataset dataset = new Dataset();
        dataset.setLifecycleStage(LifecycleStage.ACTIVE);
        UUID id = UUID.randomUUID();
        dataset.setId(id);
        dataset.setNamespace("commerce");
        dataset.setName("orders");
        when(datasetRepository.findById(id)).thenReturn(Optional.of(dataset));
        when(datasetRepository.save(any(Dataset.class))).thenAnswer(invocation -> invocation.getArgument(0));

        DatasetResponse response = datasetService.publish(id);

        assertThat(response.publishingStatus()).isEqualTo(PublishingStatus.PUBLISHED);
    }

    @Test
    void publish_whenMandatoryQualityChecksFail_rejectsPublish() {
        Dataset dataset = new Dataset();
        dataset.setLifecycleStage(LifecycleStage.ACTIVE);
        UUID id = UUID.randomUUID();
        dataset.setId(id);
        dataset.setNamespace("commerce");
        dataset.setName("orders");
        when(datasetRepository.findById(id)).thenReturn(Optional.of(dataset));
        org.mockito.Mockito.doThrow(new BusinessRuleViolationException("mandatory rule failed"))
                .when(publishGate).checkPublishable(id);

        assertThatThrownBy(() -> datasetService.publish(id))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessageContaining("mandatory rule failed");
    }

    @Test
    void updateLifecycleStage_whenArchiving_automaticallyUnpublishes() {
        Dataset dataset = new Dataset();
        dataset.setLifecycleStage(LifecycleStage.ACTIVE);
        dataset.setPublishingStatus(PublishingStatus.PUBLISHED);
        UUID id = UUID.randomUUID();
        dataset.setId(id);
        dataset.setNamespace("commerce");
        dataset.setName("orders");
        when(datasetRepository.findById(id)).thenReturn(Optional.of(dataset));
        when(datasetRepository.save(any(Dataset.class))).thenAnswer(invocation -> invocation.getArgument(0));

        DatasetResponse response = datasetService.updateLifecycleStage(id, LifecycleStage.ARCHIVED);

        assertThat(response.lifecycleStage()).isEqualTo(LifecycleStage.ARCHIVED);
        assertThat(response.publishingStatus()).isEqualTo(PublishingStatus.UNPUBLISHED);
    }

    @Test
    void updateLifecycleStage_whenAlreadyArchived_throwsBusinessRuleViolationException() {
        Dataset dataset = new Dataset();
        dataset.setLifecycleStage(LifecycleStage.ARCHIVED);
        UUID id = UUID.randomUUID();
        when(datasetRepository.findById(id)).thenReturn(Optional.of(dataset));

        assertThatThrownBy(() -> datasetService.updateLifecycleStage(id, LifecycleStage.ACTIVE))
                .isInstanceOf(BusinessRuleViolationException.class);
    }
}
