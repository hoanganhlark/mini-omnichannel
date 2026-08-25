package com.omnichannel.notification.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

    private static final int ORDER_RELATED_PARTITIONS = 3;
    private static final int SINGLE_PARTITION = 1;
    private static final short SINGLE_REPLICA = 1;

    @Bean
    public NewTopic orderEventsTopic(@Value("${app.kafka.topics.order-events}") String topicName) {
        return buildTopic(topicName, ORDER_RELATED_PARTITIONS);
    }

    @Bean
    public NewTopic orderEventsDltTopic(@Value("${app.kafka.topics.order-events}") String topicName) {
        return buildTopic(topicName + ".DLT", ORDER_RELATED_PARTITIONS);
    }

    @Bean
    public NewTopic stockEventsTopic(@Value("${app.kafka.topics.stock-events}") String topicName) {
        return buildTopic(topicName, ORDER_RELATED_PARTITIONS);
    }

    @Bean
    public NewTopic stockEventsDltTopic(@Value("${app.kafka.topics.stock-events}") String topicName) {
        return buildTopic(topicName + ".DLT", ORDER_RELATED_PARTITIONS);
    }

    @Bean
    public NewTopic notificationEventsTopic(@Value("${app.kafka.topics.notification-events}") String topicName) {
        return buildTopic(topicName, SINGLE_PARTITION);
    }

    @Bean
    public NewTopic notificationEventsDltTopic(@Value("${app.kafka.topics.notification-events}") String topicName) {
        return buildTopic(topicName + ".DLT", SINGLE_PARTITION);
    }

    private NewTopic buildTopic(String topicName, int partitions) {
        return TopicBuilder.name(topicName)
                .partitions(partitions)
                .replicas(SINGLE_REPLICA)
                .build();
    }
}
