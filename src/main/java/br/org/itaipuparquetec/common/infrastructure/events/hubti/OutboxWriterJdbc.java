package br.org.itaipuparquetec.common.infrastructure.events.hubti;

import br.org.itaipuparquetec.common.infrastructure.trail.event.UuidV7Generator;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;

import java.sql.Timestamp;
import java.time.Clock;

/**
 * Writes in the table {@code outbox} (DDL in {@code hubti-events/outbox.sql}) with a time-ordered id, so the
 * {@link OutboxRelay} publishes in the order of writing.
 */
public class OutboxWriterJdbc implements OutboxWriter {

    static final String INSERT = "insert into outbox (id, topic, message_key, payload, created_at) values (?, ?, ?, ?::jsonb, ?)";

    private final Clock clock;
    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;
    private final UuidV7Generator uuidV7Generator;

    public OutboxWriterJdbc(final Clock clock,
                            final JdbcTemplate jdbcTemplate,
                            final ObjectMapper objectMapper,
                            final UuidV7Generator uuidV7Generator) {
        this.clock = clock;
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
        this.uuidV7Generator = uuidV7Generator;
    }

    @Override
    public void write(final String topic, final String key, final Object message) {
        jdbcTemplate.update(INSERT, uuidV7Generator.next(), topic, key, toJson(message), Timestamp.from(clock.instant()));
    }

    private String toJson(final Object message) {
        try {
            return objectMapper.writeValueAsString(message);
        } catch (final JsonProcessingException exception) {
            throw new IllegalArgumentException("Invalid message of type '" + message.getClass().getSimpleName() + "': expected a JSON record", exception);
        }
    }
}
