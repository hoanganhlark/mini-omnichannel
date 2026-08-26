package com.omnichannel.common.kafka;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.errors.RetriableException;
import org.slf4j.Logger;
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

public final class KafkaListenerConfigSupport {

    public static final int DEFAULT_MAX_RETRIES = 3;
    public static final long DEFAULT_INITIAL_INTERVAL_MS = 1_000L;
    public static final double DEFAULT_MULTIPLIER = 2.0;
    public static final long DEFAULT_MAX_INTERVAL_MS = 4_000L;
    private static final String DEAD_LETTER_TOPIC_SUFFIX = ".DLT";

    private KafkaListenerConfigSupport() {
    }

    public static ConcurrentKafkaListenerContainerFactory<String, EventEnvelope> listenerContainerFactory(
            ConsumerFactory<String, EventEnvelope> consumerFactory,
            DefaultErrorHandler kafkaErrorHandler
    ) {
        ConcurrentKafkaListenerContainerFactory<String, EventEnvelope> factory =
                new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(consumerFactory);
        factory.setCommonErrorHandler(kafkaErrorHandler);
        return factory;
    }

    @SafeVarargs
    public static DefaultErrorHandler errorHandler(
            KafkaTemplate<String, EventEnvelope> kafkaTemplate,
            Logger logger,
            Class<? extends Exception>... notRetryableExceptions
    ) {
        ExponentialBackOffWithMaxRetries backOff = new ExponentialBackOffWithMaxRetries(DEFAULT_MAX_RETRIES);
        backOff.setInitialInterval(DEFAULT_INITIAL_INTERVAL_MS);
        backOff.setMultiplier(DEFAULT_MULTIPLIER);
        backOff.setMaxInterval(DEFAULT_MAX_INTERVAL_MS);

        DefaultErrorHandler errorHandler = new DefaultErrorHandler(deadLetterRecoverer(kafkaTemplate, logger), backOff);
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
        errorHandler.addNotRetryableExceptions(notRetryableExceptions);
        return errorHandler;
    }

    private static DeadLetterPublishingRecoverer deadLetterRecoverer(
            KafkaTemplate<String, EventEnvelope> kafkaTemplate,
            Logger logger
    ) {
        return new DeadLetterPublishingRecoverer(kafkaTemplate, (record, exception) -> {
            logDeadLetter(logger, record, exception);
            return new TopicPartition(record.topic() + DEAD_LETTER_TOPIC_SUFFIX, record.partition());
        });
    }

    private static void logDeadLetter(Logger logger, ConsumerRecord<?, ?> record, Exception exception) {
        Object value = record.value();
        if (value instanceof EventEnvelope event) {
            logger.error(
                    "Publishing Kafka event to DLT: eventId={}, orderNumber={}, correlationId={}, exception={}, retryCount={}",
                    event.eventId(),
                    event.orderNumber(),
                    event.correlationId(),
                    exception.getClass().getName(),
                    DEFAULT_MAX_RETRIES
            );
            return;
        }

        logger.error(
                "Publishing Kafka record to DLT: topic={}, partition={}, offset={}, exception={}, retryCount={}",
                record.topic(),
                record.partition(),
                record.offset(),
                exception.getClass().getName(),
                DEFAULT_MAX_RETRIES
        );
    }
}
