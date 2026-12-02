package com.datamesh.events.consumer;

import com.datamesh.events.consumer.domain.ProcessedEvent;
import com.datamesh.events.consumer.repository.ProcessedEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * Audits every metadata event emitted via the outbox. Demonstrates idempotent consumption: the
 * (eventId, consumerGroup) pair is recorded through a unique constraint, so re-delivery of the
 * same event (consumer restart, rebalance, at-least-once redelivery) is a no-op rather than a
 * duplicate side effect.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MetadataEventConsumer {

    public static final String CONSUMER_GROUP = "datamesh-audit-consumer";

    private final ProcessedEventRepository processedEventRepository;

    @KafkaListener(
            topics = {"datamesh.dataset-events", "datamesh.schema-events", "datamesh.lineage-events", "datamesh.pipeline-events"},
            groupId = CONSUMER_GROUP)
    @Transactional
    public void onMetadataEvent(ConsumerRecord<String, String> record) {
        UUID eventId = extractHeader(record, "eventId");
        String eventType = extractHeaderAsString(record, "eventType");

        if (eventId == null) {
            log.warn("Discarding metadata event on topic {} with no eventId header", record.topic());
            return;
        }

        if (!markProcessed(eventId)) {
            log.debug("Skipping already-processed event {} ({})", eventId, eventType);
            return;
        }

        log.info("Processed metadata event {} type={} topic={} key={} payload={}",
                eventId, eventType, record.topic(), record.key(), record.value());
    }

    private boolean markProcessed(UUID eventId) {
        if (processedEventRepository.existsByEventIdAndConsumerGroup(eventId, CONSUMER_GROUP)) {
            return false;
        }
        try {
            ProcessedEvent processedEvent = new ProcessedEvent();
            processedEvent.setEventId(eventId);
            processedEvent.setConsumerGroup(CONSUMER_GROUP);
            processedEventRepository.save(processedEvent);
            return true;
        } catch (DataIntegrityViolationException e) {
            // Lost a race with a concurrent consumer instance on the same partition; already handled.
            return false;
        }
    }

    private UUID extractHeader(ConsumerRecord<String, String> record, String key) {
        String value = extractHeaderAsString(record, key);
        return value == null ? null : UUID.fromString(value);
    }

    private String extractHeaderAsString(ConsumerRecord<String, String> record, String key) {
        var header = record.headers().lastHeader(key);
        return header == null ? null : new String(header.value(), StandardCharsets.UTF_8);
    }
}
