package com.omnichannel.common.kafka;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaAdmin.NewTopics;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@AutoConfiguration
@EnableConfigurationProperties(CommonKafkaProperties.class)
public class CommonKafkaAutoConfiguration {

    @Bean
    NewTopics appKafkaTopics(CommonKafkaProperties properties) {
        List<NewTopic> topics = new ArrayList<>();
        for (Map.Entry<String, CommonKafkaProperties.Topic> entry : properties.topics().entrySet()) {
            CommonKafkaProperties.Topic topic = entry.getValue();
            topics.add(buildTopic(topic.name(), topic.partitions(), topic.replicas()));
            topics.add(buildTopic(topic.name() + properties.deadLetter().suffix(), topic.partitions(), topic.replicas()));
        }
        return new NewTopics(topics.toArray(NewTopic[]::new));
    }

    private NewTopic buildTopic(String topicName, int partitions, short replicas) {
        return TopicBuilder.name(topicName)
                .partitions(partitions)
                .replicas(replicas)
                .build();
    }
}
