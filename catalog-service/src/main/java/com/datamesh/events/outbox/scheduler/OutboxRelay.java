package com.datamesh.events.outbox.scheduler;

import com.datamesh.events.outbox.domain.OutboxEvent;
import com.datamesh.events.outbox.domain.OutboxStatus;
import com.datamesh.events.outbox.repository.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.header.internals.RecordHeader;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Polls PENDING outbox rows and relays them to Kafka. A row is only marked PUBLISHED once the
 * broker has acknowledged it; a send failure leaves it PENDING (retried on the next poll) until
 * {@code MAX_RETRIES} is exceeded, at which point it is marked FAILED for manual inspection —
 * the outbox-level equivalent of a dead-letter queue.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxRelay {

    private static final int MAX_RETRIES = 5;

    private final OutboxEventRepository outboxEventRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;

    @Scheduled(fixedDelayString = "${datamesh.outbox.poll-interval-ms:2000}")
    @Transactional
    public void publishPending() {
        List<OutboxEvent> batch = outboxEventRepository.findTop50ByStatusOrderByCreatedAtAsc(OutboxStatus.PENDING);
        for (OutboxEvent event : batch) {
            publish(event);
        }
    }

    private void publish(OutboxEvent event) {
        ProducerRecord<String, String> record = new ProducerRecord<>(
                event.getAggregateType().topic(), null, event.getAggregateId().toString(), event.getPayload());
        record.headers().add(new RecordHeader("eventId", event.getId().toString().getBytes(StandardCharsets.UTF_8)));
        record.headers().add(new RecordHeader("eventType", event.getEventType().getBytes(StandardCharsets.UTF_8)));

        try {
            kafkaTemplate.send(record).get(5, TimeUnit.SECONDS);
            event.setStatus(OutboxStatus.PUBLISHED);
            event.setPublishedAt(Instant.now());
        } catch (Exception e) {
            event.setRetryCount(event.getRetryCount() + 1);
            if (event.getRetryCount() >= MAX_RETRIES) {
                event.setStatus(OutboxStatus.FAILED);
                log.error("Outbox event {} failed permanently after {} retries", event.getId(), MAX_RETRIES, e);
            } else {
                log.warn("Outbox event {} publish attempt {} failed, will retry", event.getId(), event.getRetryCount(), e);
            }
        }
    }
}
