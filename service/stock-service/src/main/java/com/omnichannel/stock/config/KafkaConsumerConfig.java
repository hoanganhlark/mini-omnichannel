package com.omnichannel.stock.config;

import com.omnichannel.stock.event.EventEnvelope;
import com.omnichannel.stock.exception.InsufficientStockException;
import com.omnichannel.stock.exception.ProductStockNotFoundException;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.errors.RetriableException;
import org.apache.kafka.common.TopicPartition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.dao.RecoverableDataAccessException;
import org.springframework.dao.TransientDataAccessException;
import org.springframework.jdbc.CannotGetJdbcConnectionException;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.ExponentialBackOffWithMaxRetries;

import java.io.IOException;
import java.net.SocketTimeoutException;

@Configuration
public class KafkaConsumerConfig {

    private static final Logger LOGGER = LoggerFactory.getLogger(KafkaConsumerConfig.class);
    private static final int MAX_RETRIES = 3;
    private static final long INITIAL_INTERVAL_MS = 1_000L;
    private static final double MULTIPLIER = 2.0;
    private static final long MAX_INTERVAL_MS = 4_000L;

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, EventEnvelope> kafkaListenerContainerFactory(
            ConsumerFactory<String, EventEnvelope> consumerFactory,
            DefaultErrorHandler kafkaErrorHandler
    ) {
        ConcurrentKafkaListenerContainerFactory<String, EventEnvelope> factory =
                new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(consumerFactory);
        factory.setCommonErrorHandler(kafkaErrorHandler);
        return factory;
    }

    @Bean
    public DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<String, EventEnvelope> kafkaTemplate) {
        ExponentialBackOffWithMaxRetries backOff = new ExponentialBackOffWithMaxRetries(MAX_RETRIES);
        backOff.setInitialInterval(INITIAL_INTERVAL_MS);
        backOff.setMultiplier(MULTIPLIER);
        backOff.setMaxInterval(MAX_INTERVAL_MS);

        DefaultErrorHandler errorHandler = new DefaultErrorHandler(deadLetterRecoverer(kafkaTemplate), backOff);
        errorHandler.defaultFalse();
        errorHandler.addRetryableExceptions(
                CannotGetJdbcConnectionException.class,
                IOException.class,
                QueryTimeoutException.class,
                RecoverableDataAccessException.class,
                RetriableException.class,
                SocketTimeoutException.class,
                TransientDataAccessException.class
        );
        errorHandler.addNotRetryableExceptions(
                IllegalArgumentException.class,
                InsufficientStockException.class,
                ProductStockNotFoundException.class
        );
        return errorHandler;
    }

    private DeadLetterPublishingRecoverer deadLetterRecoverer(KafkaTemplate<String, EventEnvelope> kafkaTemplate) {
        return new DeadLetterPublishingRecoverer(kafkaTemplate, (record, exception) -> {
            logDeadLetter(record, exception);
            return new TopicPartition(record.topic() + ".DLT", record.partition());
        });
    }

    private void logDeadLetter(ConsumerRecord<?, ?> record, Exception exception) {
        Object value = record.value();
        if (value instanceof EventEnvelope event) {
            LOGGER.error(
                    "Publishing Kafka event to DLT: eventId={}, orderNumber={}, correlationId={}, exception={}, retryCount={}",
                    event.eventId(),
                    event.orderNumber(),
                    event.correlationId(),
                    exception.getClass().getName(),
                    MAX_RETRIES
            );
            return;
        }

        LOGGER.error(
                "Publishing Kafka record to DLT: topic={}, partition={}, offset={}, exception={}, retryCount={}",
                record.topic(),
                record.partition(),
                record.offset(),
                exception.getClass().getName(),
                MAX_RETRIES
        );
    }
}
