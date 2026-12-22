package br.org.itaipuparquetec.common.infrastructure.events.hubti;

import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Publishes the messages of the {@code outbox} of the current tenant in the order of writing, one at a time, and
 * deletes each one after Kafka confirms it (at least once). Only one instance of the module relays at a time (advisory
 * lock of the transaction), and the first failure stops the batch, to keep the order of the sequence of each event.
 */
@Slf4j
public class OutboxRelay {

    static final String LOCK = "select pg_try_advisory_xact_lock(hashtext('hubti-events-outbox'))";
    static final String SELECT = "select id, topic, message_key, payload from outbox order by id limit ?";
    static final String DELETE = "delete from outbox where id = ?";

    private final int batchSize;
    private final Duration sendTimeout;
    private final JdbcTemplate jdbcTemplate;
    private final TransactionTemplate transactionTemplate;
    private final KafkaTemplate<String, String> kafkaTemplate;

    public OutboxRelay(final int batchSize,
                       final Duration sendTimeout,
                       final JdbcTemplate jdbcTemplate,
                       final TransactionTemplate transactionTemplate,
                       final KafkaTemplate<String, String> kafkaTemplate) {
        this.batchSize = batchSize;
        this.sendTimeout = sendTimeout;
        this.jdbcTemplate = jdbcTemplate;
        this.transactionTemplate = transactionTemplate;
        this.kafkaTemplate = kafkaTemplate;
    }

    public int relayInTheCurrentTenant() {
        final var published = transactionTemplate.execute(status -> relayHoldingTheLock());
        return published == null ? 0 : published;
    }

    private int relayHoldingTheLock() {
        if (!Boolean.TRUE.equals(jdbcTemplate.queryForObject(LOCK, Boolean.class))) {
            return 0;
        }
        final var messages = jdbcTemplate.query(SELECT, (row, number) -> new OutboxMessage(row.getObject("id", UUID.class),
                row.getString("topic"), row.getString("message_key"), row.getString("payload")), batchSize);
        var published = 0;
        for (final var message : messages) {
            if (!publish(message)) {
                return published;
            }
            published++;
        }
        return published;
    }

    private boolean publish(final OutboxMessage message) {
        try {
            kafkaTemplate.send(message.topic(), message.key(), message.payload()).get(sendTimeout.toMillis(), TimeUnit.MILLISECONDS);
            jdbcTemplate.update(DELETE, message.id());
            return true;
        } catch (final InterruptedException exception) {
            Thread.currentThread().interrupt();
            logTheFailureOf(message, exception);
        } catch (final ExecutionException | TimeoutException | RuntimeException exception) {
            logTheFailureOf(message, exception);
        }
        return false;
    }

    private static void logTheFailureOf(final OutboxMessage message, final Exception exception) {
        log.atError().addKeyValue("outboxId", message.id()).addKeyValue("topic", message.topic())
                .setCause(exception).log("The message of the outbox was not published; it stays for the next attempt");
    }

    record OutboxMessage(UUID id, String topic, String key, String payload) {
    }
}
