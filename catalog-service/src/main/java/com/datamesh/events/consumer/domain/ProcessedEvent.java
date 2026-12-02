package com.datamesh.events.consumer.domain;

import com.datamesh.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

/**
 * Idempotency ledger for Kafka consumers: a (event_id, consumer_group) pair is recorded the first
 * time it is handled, so re-delivery (consumer restarts, rebalances, at-least-once redelivery)
 * is detected and skipped rather than re-applied.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "processed_events", uniqueConstraints = {
        @UniqueConstraint(name = "uq_processed_event", columnNames = {"event_id", "consumer_group"})
})
public class ProcessedEvent extends BaseEntity {

    @Column(name = "event_id", nullable = false)
    private UUID eventId;

    @Column(name = "consumer_group", nullable = false, length = 150)
    private String consumerGroup;
}
