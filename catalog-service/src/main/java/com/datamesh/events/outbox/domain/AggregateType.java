package com.datamesh.events.outbox.domain;

public enum AggregateType {
    DATASET("datamesh.dataset-events"),
    SCHEMA("datamesh.schema-events"),
    LINEAGE("datamesh.lineage-events"),
    PIPELINE("datamesh.pipeline-events");

    private final String topic;

    AggregateType(String topic) {
        this.topic = topic;
    }

    public String topic() {
        return topic;
    }
}
