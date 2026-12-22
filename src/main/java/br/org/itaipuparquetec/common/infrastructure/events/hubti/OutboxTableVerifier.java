package br.org.itaipuparquetec.common.infrastructure.events.hubti;

import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Stops the start of the module when the table {@code outbox} does not exist in its schema
 * ({@link MissingOutboxTableException}). Runs after the migrations: the data source of the module waits for them (the
 * Flyway of the Spring Boot, or the migration of the tenants of the multitenancy), and the default tenant is checked.
 */
public class OutboxTableVerifier implements SmartInitializingSingleton {

    static final String EXISTS = "select to_regclass('outbox') is not null";

    private final JdbcTemplate jdbcTemplate;

    public OutboxTableVerifier(final JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void afterSingletonsInstantiated() {
        if (!Boolean.TRUE.equals(jdbcTemplate.queryForObject(EXISTS, Boolean.class))) {
            throw new MissingOutboxTableException();
        }
    }
}
