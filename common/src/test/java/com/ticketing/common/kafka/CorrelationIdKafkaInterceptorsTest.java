package com.ticketing.common.kafka;

import com.ticketing.common.web.CorrelationIdFilter;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Plain unit tests: no Kafka broker, records are created in memory.
 */
class CorrelationIdKafkaInterceptorsTest {
    private final CorrelationIdProducerInterceptor producer = new CorrelationIdProducerInterceptor();
    private final CorrelationIdRecordInterceptor consumer = new CorrelationIdRecordInterceptor();

    @AfterEach
    void clearMdc() {
        MDC.clear();
    }

    @Test
    void producerCopiesIdFromMdcToHeader() {
        MDC.put(CorrelationIdFilter.MDC_KEY, "abc-123");

        ProducerRecord<Object, Object> record = producer.onSend(new ProducerRecord<>("seat-events", "key", "value"));

        assertThat(headerOf(record)).isEqualTo("abc-123");
    }

    @Test
    void producerAddsNoHeaderWithoutId() {
        ProducerRecord<Object, Object> record = producer.onSend(new ProducerRecord<>("seat-events", "key", "value"));

        assertThat(record.headers().lastHeader(CorrelationIdFilter.HEADER)).isNull();
    }

    @Test
    void consumerPutsHeaderIntoMdc_andRemovesItAfterRecord() {
        ConsumerRecord<Object, Object> record = new ConsumerRecord<>("seat-events", 0, 0L, "key", "value");
        record.headers().add(CorrelationIdFilter.HEADER, "abc-123".getBytes(StandardCharsets.UTF_8));

        consumer.intercept(record, null);
        assertThat(MDC.get(CorrelationIdFilter.MDC_KEY)).isEqualTo("abc-123");

        consumer.afterRecord(record, null);
        assertThat(MDC.get(CorrelationIdFilter.MDC_KEY)).isNull();
    }

    @Test
    void consumerCreatesNewIdWhenHeaderIsMissing() {
        consumer.intercept(new ConsumerRecord<>("seat-events", 0, 0L, "key", "value"), null);

        assertThat(MDC.get(CorrelationIdFilter.MDC_KEY)).isNotBlank();
    }

    private static String headerOf(ProducerRecord<Object, Object> record) {
        return new String(record.headers().lastHeader(CorrelationIdFilter.HEADER).value(), StandardCharsets.UTF_8);
    }
}
