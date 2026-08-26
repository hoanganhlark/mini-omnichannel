package com.omnichannel.common.kafka;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.Map;

@ConfigurationProperties(prefix = "app.kafka")
public record CommonKafkaProperties(
        DeadLetter deadLetter,
        Listener listener,
        Map<String, Topic> topics
) {

    public record DeadLetter(String suffix) {
    }

    public record Listener(Retry retry) {
    }

    public record Retry(
            int maxRetries,
            Duration initialInterval,
            double multiplier,
            Duration maxInterval
    ) {
    }

    public record Topic(String name, int partitions, short replicas) {
    }
}
