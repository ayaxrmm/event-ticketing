package com.ticketing.common.test;

import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.KafkaContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.utility.DockerImageName;

/**
 * Base class for integration tests of a service that uses PostgreSQL and Kafka
 * (booking-service, event-service, payment-service).
 *
 * Usage: {@code class PaymentServiceIT extends PostgresKafkaIntegrationTest { ... }}
 *
 * It inherits the PostgreSQL container and adds a Kafka broker.
 * @ServiceConnection sets spring.kafka.bootstrap-servers to this broker.
 */
public abstract class PostgresKafkaIntegrationTest extends PostgresIntegrationTest {

    @Container
    @ServiceConnection
    protected static final KafkaContainer KAFKA = new KafkaContainer(DockerImageName.parse("confluentinc/cp-kafka:7.6.1"));
}
