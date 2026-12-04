package com.ticketing.common.kafka;

import com.ticketing.common.web.CorrelationIdFilter;
import org.apache.kafka.clients.producer.ProducerInterceptor;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.slf4j.MDC;

import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * Producer side: before a message is sent, copy the correlation id of the current request
 * (from MDC) into the Kafka header X-Correlation-Id.
 *
 * Kafka calls onSend() in the thread that called kafkaTemplate.send(), so the MDC of the
 * HTTP request or of the Kafka listener that is running is still available here.
 */
public class CorrelationIdProducerInterceptor implements ProducerInterceptor<Object, Object> {

    @Override
    public ProducerRecord<Object, Object> onSend(ProducerRecord<Object, Object> record) {
        String correlationId = MDC.get(CorrelationIdFilter.MDC_KEY);
        boolean alreadySet = record.headers().lastHeader(CorrelationIdFilter.HEADER) != null;
        if (correlationId != null && !alreadySet) {
            record.headers().add(CorrelationIdFilter.HEADER, correlationId.getBytes(StandardCharsets.UTF_8));
        }
        return record;
    }

    @Override
    public void onAcknowledgement(RecordMetadata metadata, Exception exception) {
        // nothing to do after the broker answers
    }

    @Override
    public void close() {
        // no resources to free
    }

    @Override
    public void configure(Map<String, ?> configs) {
        // no settings
    }
}
