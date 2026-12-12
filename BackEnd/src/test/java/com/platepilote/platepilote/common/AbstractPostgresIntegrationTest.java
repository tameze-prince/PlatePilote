package com.platepilote.platepilote.common;

/**
 * Backward-compatible name for PostgreSQL integration tests.
 *
 * <p>The canonical integration-test base is {@link AbstractIntegrationTest}.
 * It owns the shared Testcontainers PostgreSQL instance, applies the complete
 * Flyway migration chain, and configures Hibernate schema validation.
 *
 * <p>Keep this alias so existing test classes can migrate independently
 * without accidentally enabling the retired Liquibase configuration.
 *
 * @deprecated Extend {@link AbstractIntegrationTest} directly in new tests.
 */
@Deprecated(forRemoval = false)
public abstract class AbstractPostgresIntegrationTest extends AbstractIntegrationTest {
}
