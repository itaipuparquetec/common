package br.org.itaipuparquetec.common.infrastructure.events.hubti;

import br.org.itaipuparquetec.common.infrastructure.trail.event.UuidV7Generator;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Random;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class OutboxWriterJdbcTest {

    private final Clock clock = Clock.fixed(Instant.EPOCH, ZoneOffset.UTC);
    private final JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
    private final OutboxWriterJdbc outboxWriterJdbc = new OutboxWriterJdbc(clock, jdbcTemplate, new ObjectMapper(),
            new UuidV7Generator(clock, new Random(1)));

    @Test
    void mustInsertTheMessageAsJsonWithTheMomentOfWriting() {
        final var eventId = UUID.fromString("01939a5e-7c00-7a1b-9c3d-2f4e5a6b7c8d");

        outboxWriterJdbc.write(HubtiTopics.EVENT_DELETED, eventId.toString(), new EventDeletedMessage(eventId, "hubti", "reactions", null));

        verify(jdbcTemplate).update(eq(OutboxWriterJdbc.INSERT), any(UUID.class), eq(HubtiTopics.EVENT_DELETED), eq(eventId.toString()),
                eq("{\"eventId\":\"01939a5e-7c00-7a1b-9c3d-2f4e5a6b7c8d\",\"tenant\":\"hubti\",\"source\":\"reactions\",\"occurredAt\":null}"),
                eq(Timestamp.from(Instant.EPOCH)));
    }

    @Test
    void mustRefuseTheMessageThatIsNotJson() {
        final var message = new Object();

        assertThatThrownBy(() -> outboxWriterJdbc.write(HubtiTopics.EVENT_DELETED, "key", message))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid message of type 'Object'");
    }
}
