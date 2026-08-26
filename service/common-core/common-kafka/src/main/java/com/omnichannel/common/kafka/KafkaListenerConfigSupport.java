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
            CommonKafkaProperties properties,
            Class<? extends Exception>... notRetryableExceptions
    ) {
        CommonKafkaProperties.Retry retry = properties.listener().retry();
        ExponentialBackOffWithMaxRetries backOff = new ExponentialBackOffWithMaxRetries(retry.maxRetries());
        backOff.setInitialInterval(retry.initialInterval().toMillis());
        backOff.setMultiplier(retry.multiplier());
        backOff.setMaxInterval(retry.maxInterval().toMillis());

        DefaultErrorHandler errorHandler = new DefaultErrorHandler(
                deadLetterRecoverer(kafkaTemplate, logger, properties),
                backOff
        );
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
            Logger logger,
            CommonKafkaProperties properties
    ) {
        return new DeadLetterPublishingRecoverer(kafkaTemplate, (record, exception) -> {
            logDeadLetter(logger, record, exception, properties.listener().retry().maxRetries());
            return new TopicPartition(record.topic() + properties.deadLetter().suffix(), record.partition());
        });
    }

    private static void logDeadLetter(
            Logger logger,
            ConsumerRecord<?, ?> record,
            Exception exception,
            int maxRetries
    ) {
        Object value = record.value();
        if (value instanceof EventEnvelope event) {
            logger.error(
                    "Publishing Kafka event to DLT: eventId={}, orderNumber={}, correlationId={}, exception={}, retryCount={}",
                    event.eventId(),
                    event.orderNumber(),
                    event.correlationId(),
                    exception.getClass().getName(),
                    maxRetries
            );
            return;
        }

        logger.error(
                "Publishing Kafka record to DLT: topic={}, partition={}, offset={}, exception={}, retryCount={}",
                record.topic(),
                record.partition(),
                record.offset(),
                exception.getClass().getName(),
                maxRetries
        );
    }
}
