package com.ticketing.common.test;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Base class for integration tests of a service that needs only PostgreSQL (identity-service).
 *
 * Usage: {@code class IdentityServiceIT extends PostgresIntegrationTest { ... }}
 *
 * - Testcontainers starts a real PostgreSQL 16 in Docker before the tests of the class.
 * - @ServiceConnection gives its URL, user and password to Spring's DataSource,
 *   so no datasource properties are needed in the test.
 * - Flyway runs the service's migrations on this empty database, so V1..Vn are tested too.
 */
@SpringBootTest
@ActiveProfiles("test")
@Testcontainers
public abstract class PostgresIntegrationTest {

    @Container
    @ServiceConnection
    protected static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");
}
