package com.datamesh.events.config;

import com.datamesh.events.outbox.domain.AggregateType;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

    private static final int PARTITIONS = 3;
    private static final short REPLICATION_FACTOR = 1;

    @Bean
    public NewTopic datasetEventsTopic() {
        return topic(AggregateType.DATASET.topic());
    }

    @Bean
    public NewTopic datasetEventsDlt() {
        return topic(AggregateType.DATASET.topic() + ".DLT");
    }

    @Bean
    public NewTopic schemaEventsTopic() {
        return topic(AggregateType.SCHEMA.topic());
    }

    @Bean
    public NewTopic schemaEventsDlt() {
        return topic(AggregateType.SCHEMA.topic() + ".DLT");
    }

    @Bean
    public NewTopic lineageEventsTopic() {
        return topic(AggregateType.LINEAGE.topic());
    }

    @Bean
    public NewTopic lineageEventsDlt() {
        return topic(AggregateType.LINEAGE.topic() + ".DLT");
    }

    @Bean
    public NewTopic pipelineEventsTopic() {
        return topic(AggregateType.PIPELINE.topic());
    }

    @Bean
    public NewTopic pipelineEventsDlt() {
        return topic(AggregateType.PIPELINE.topic() + ".DLT");
    }

    private NewTopic topic(String name) {
        return TopicBuilder.name(name).partitions(PARTITIONS).replicas(REPLICATION_FACTOR).build();
    }
}
