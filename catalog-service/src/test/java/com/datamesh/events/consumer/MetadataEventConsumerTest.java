package com.datamesh.events.consumer;

import com.datamesh.events.consumer.domain.ProcessedEvent;
import com.datamesh.events.consumer.repository.ProcessedEventRepository;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.internals.RecordHeader;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MetadataEventConsumerTest {

    @Mock
    private ProcessedEventRepository processedEventRepository;

    private MetadataEventConsumer consumer;

    @BeforeEach
    void setUp() {
        consumer = new MetadataEventConsumer(processedEventRepository);
    }

    private ConsumerRecord<String, String> recordWithHeaders(UUID eventId, String eventType) {
        ConsumerRecord<String, String> record = new ConsumerRecord<>(
                "datamesh.dataset-events", 0, 0L, "key", "{\"name\":\"orders\"}");
        record.headers().add(new RecordHeader("eventId", eventId.toString().getBytes(StandardCharsets.UTF_8)));
        record.headers().add(new RecordHeader("eventType", eventType.getBytes(StandardCharsets.UTF_8)));
        return record;
    }

    @Test
    void onMetadataEvent_whenNotYetProcessed_marksProcessed() {
        UUID eventId = UUID.randomUUID();
        when(processedEventRepository.existsByEventIdAndConsumerGroup(eventId, MetadataEventConsumer.CONSUMER_GROUP))
                .thenReturn(false);

        consumer.onMetadataEvent(recordWithHeaders(eventId, "DATASET_CREATED"));

        verify(processedEventRepository).save(any(ProcessedEvent.class));
    }

    @Test
    void onMetadataEvent_whenAlreadyProcessed_skipsSilently() {
        UUID eventId = UUID.randomUUID();
        when(processedEventRepository.existsByEventIdAndConsumerGroup(eventId, MetadataEventConsumer.CONSUMER_GROUP))
                .thenReturn(true);

        consumer.onMetadataEvent(recordWithHeaders(eventId, "DATASET_CREATED"));

        verify(processedEventRepository, never()).save(any(ProcessedEvent.class));
    }

    @Test
    void onMetadataEvent_whenConcurrentInsertRace_toleratesConstraintViolation() {
        UUID eventId = UUID.randomUUID();
        when(processedEventRepository.existsByEventIdAndConsumerGroup(eventId, MetadataEventConsumer.CONSUMER_GROUP))
                .thenReturn(false);
        when(processedEventRepository.save(any(ProcessedEvent.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate key"));

        consumer.onMetadataEvent(recordWithHeaders(eventId, "DATASET_CREATED"));
        // No exception propagates; the race is treated as "already handled by a concurrent consumer".
    }

    @Test
    void onMetadataEvent_withoutEventIdHeader_isDiscarded() {
        ConsumerRecord<String, String> record = new ConsumerRecord<>(
                "datamesh.dataset-events", 0, 0L, "key", "{}");

        consumer.onMetadataEvent(record);

        verify(processedEventRepository, never()).existsByEventIdAndConsumerGroup(any(), any());
    }
}
