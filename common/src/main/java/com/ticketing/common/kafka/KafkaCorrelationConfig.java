package com.ticketing.common.kafka;

import org.apache.kafka.clients.producer.ProducerConfig;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.kafka.DefaultKafkaProducerFactoryCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.listener.RecordInterceptor;

import java.util.Map;

/**
 * Turns on correlation id propagation through Kafka in every service that uses Kafka:
 *  - the producer interceptor is added to the producer factory that Spring Boot creates;
 *  - Spring Boot puts a single RecordInterceptor bean into every @KafkaListener container.
 */
@Configuration
@ConditionalOnClass(name = "org.springframework.kafka.core.KafkaTemplate")
public class KafkaCorrelationConfig {

    @Bean
    public DefaultKafkaProducerFactoryCustomizer correlationIdProducerCustomizer() {
        return factory -> factory.updateConfigs(Map.of(
                ProducerConfig.INTERCEPTOR_CLASSES_CONFIG, CorrelationIdProducerInterceptor.class.getName()));
    }

    @Bean
    public RecordInterceptor<Object, Object> correlationIdRecordInterceptor() {
        return new CorrelationIdRecordInterceptor();
    }
}
