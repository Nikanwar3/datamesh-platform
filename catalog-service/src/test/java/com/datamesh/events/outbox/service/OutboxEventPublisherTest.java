package com.datamesh.events.outbox.service;

import com.datamesh.events.outbox.domain.AggregateType;
import com.datamesh.events.outbox.domain.OutboxEvent;
import com.datamesh.events.outbox.domain.OutboxStatus;
import com.datamesh.events.outbox.repository.OutboxEventRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OutboxEventPublisherTest {

    @Mock
    private OutboxEventRepository outboxEventRepository;

    private OutboxEventPublisher publisher;

    @BeforeEach
    void setUp() {
        publisher = new OutboxEventPublisher(outboxEventRepository, new ObjectMapper());
    }

    @Test
    void enqueue_savesPendingEventWithSerializedPayload() {
        when(outboxEventRepository.save(any(OutboxEvent.class))).thenAnswer(inv -> inv.getArgument(0));
        UUID aggregateId = UUID.randomUUID();

        publisher.enqueue(AggregateType.DATASET, aggregateId, "DATASET_CREATED", Map.of("namespace", "commerce"));

        ArgumentCaptor<OutboxEvent> captor = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(outboxEventRepository).save(captor.capture());
        OutboxEvent saved = captor.getValue();
        assertThat(saved.getAggregateType()).isEqualTo(AggregateType.DATASET);
        assertThat(saved.getAggregateId()).isEqualTo(aggregateId);
        assertThat(saved.getEventType()).isEqualTo("DATASET_CREATED");
        assertThat(saved.getStatus()).isEqualTo(OutboxStatus.PENDING);
        assertThat(saved.getPayload()).contains("commerce");
    }
}
