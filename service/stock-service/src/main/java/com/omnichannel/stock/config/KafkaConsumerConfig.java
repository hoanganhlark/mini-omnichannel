package com.omnichannel.stock.config;

import com.omnichannel.common.kafka.CommonKafkaProperties;
import com.omnichannel.common.kafka.EventEnvelope;
import com.omnichannel.common.kafka.KafkaListenerConfigSupport;
import com.omnichannel.stock.exception.InsufficientStockException;
import com.omnichannel.stock.exception.ProductStockNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DefaultErrorHandler;

@Configuration
public class KafkaConsumerConfig {

    private static final Logger LOGGER = LoggerFactory.getLogger(KafkaConsumerConfig.class);

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, EventEnvelope> kafkaListenerContainerFactory(
            ConsumerFactory<String, EventEnvelope> consumerFactory,
            DefaultErrorHandler kafkaErrorHandler
    ) {
        return KafkaListenerConfigSupport.listenerContainerFactory(consumerFactory, kafkaErrorHandler);
    }

    @Bean
    public DefaultErrorHandler kafkaErrorHandler(
            KafkaTemplate<String, EventEnvelope> kafkaTemplate,
            CommonKafkaProperties properties
    ) {
        return KafkaListenerConfigSupport.errorHandler(
                kafkaTemplate,
                LOGGER,
                properties,
                IllegalArgumentException.class,
                InsufficientStockException.class,
                ProductStockNotFoundException.class
        );
    }
}
