package com.omnichannel.notification.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

    private static final int SINGLE_PARTITION = 1;
    private static final short SINGLE_REPLICA = 1;

    @Bean
    public NewTopic orderEventsTopic(@Value("${app.kafka.topics.order-events}") String topicName) {
        return buildTopic(topicName);
    }

    @Bean
    public NewTopic stockEventsTopic(@Value("${app.kafka.topics.stock-events}") String topicName) {
        return buildTopic(topicName);
    }

    @Bean
    public NewTopic notificationEventsTopic(@Value("${app.kafka.topics.notification-events}") String topicName) {
        return buildTopic(topicName);
    }

    private NewTopic buildTopic(String topicName) {
        return TopicBuilder.name(topicName)
                .partitions(SINGLE_PARTITION)
                .replicas(SINGLE_REPLICA)
                .build();
    }
}
