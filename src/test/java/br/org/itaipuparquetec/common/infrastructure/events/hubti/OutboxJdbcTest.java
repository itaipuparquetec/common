package br.org.itaipuparquetec.common.infrastructure.events.hubti;

import br.org.itaipuparquetec.common.infrastructure.trail.event.UuidV7Generator;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.Network;
import org.testcontainers.images.builder.ImageFromDockerfile;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.when;

@Testcontainers
class OutboxJdbcTest {

    private static final Instant NOW = Instant.parse("2026-12-22T09:00:00Z");
    private static final GenericContainer<?> POSTGRES = new GenericContainer<>(new ImageFromDockerfile()
            .withFileFromPath("Dockerfile", Paths.get("src/test/resources/postgres/Dockerfile")))
            .withEnv("POSTGRES_DB", "hubti")
            .withEnv("POSTGRES_USER", "hubti")
            .withEnv("POSTGRES_PASSWORD", "hubti")
            .withExposedPorts(5433)
            .withNetworkAliases("localhost")
            .withNetwork(Network.SHARED)
            .withNetworkMode("bridge")
            .withStartupTimeout(Duration.ofMinutes(2))
            .withStartupAttempts(3);

    static {
        POSTGRES.start();
    }

    private final JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource());
    @SuppressWarnings("unchecked")
    private final KafkaTemplate<String, String> kafkaTemplate = mock(KafkaTemplate.class);
    private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
    private final UuidV7Generator uuidV7Generator = new UuidV7Generator(Clock.systemUTC(), new SecureRandom());
    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules().disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    private final HubtiEventPublisher hubtiEventPublisher = new HubtiEventPublisher(clock, "reactions",
            new OutboxWriterJdbc(clock, jdbcTemplate, objectMapper, uuidV7Generator), uuidV7Generator);

    @BeforeEach
    void createTheOutbox() throws Exception {
        jdbcTemplate.execute("drop table if exists outbox");
        jdbcTemplate.execute(new ClassPathResource("hubti-events/outbox.sql").getContentAsString(StandardCharsets.UTF_8));
    }

    @Test
    void mustWriteTheSequenceInTheOrderOfTheActionWithTheContractOfTheTopic() {
        final var eventId = hubtiEventPublisher.publish(aReaction());

        final var rows = jdbcTemplate.queryForList("select topic, message_key, payload::text as payload, created_at from outbox order by id");

        assertThat(rows).hasSize(6);
        assertThat(rows).allSatisfy(row -> {
            assertThat(row).containsEntry("topic", HubtiTopics.EVENT_RECORDED).containsEntry("message_key", eventId.toString());
            assertThat(row.get("created_at").toString()).isNotBlank();
        });
        assertThat(rows.getFirst().get("payload").toString())
                .contains("\"kind\": \"EVENT\"", "\"source\": \"reactions\"", "\"occurredAt\": \"2026-12-22T09:00:00Z\"")
                .doesNotContain("index", "theEvent");
        assertThat(rows.get(1).get("payload").toString()).contains("\"kind\": \"ATTRIBUTE\"", "\"index\": 1");
        assertThat(rows.getLast().get("payload").toString()).contains("\"kind\": \"ACK\"", "\"attributeCount\": 4");
    }

    @Test
    void mustRelayTheOutboxInOrderAndEmptyIt() {
        final var eventId = hubtiEventPublisher.publish(aReaction());
        hubtiEventPublisher.publishTheDeletionOf(eventId, "hubti");
        when(kafkaTemplate.send(any(), any(), any())).thenReturn(CompletableFuture.completedFuture(sendResult()));
        final var outboxRelay = new OutboxRelay(100, Duration.ofSeconds(5), jdbcTemplate,
                new TransactionTemplate(new DataSourceTransactionManager(jdbcTemplate.getDataSource())), kafkaTemplate);

        final var published = outboxRelay.relayInTheCurrentTenant();

        assertThat(published).isEqualTo(7);
        assertThat(jdbcTemplate.queryForObject("select count(*) from outbox", Integer.class)).isZero();
        final var inOrder = inOrder(kafkaTemplate);
        inOrder.verify(kafkaTemplate, times(6)).send(eq(HubtiTopics.EVENT_RECORDED),
                eq(eventId.toString()), any());
        inOrder.verify(kafkaTemplate).send(eq(HubtiTopics.EVENT_DELETED),
                eq(eventId.toString()), any());
    }

    @Test
    void mustLetTheModuleStartOnlyWithTheTableOutbox() {
        final var outboxTableVerifier = new OutboxTableVerifier(jdbcTemplate);

        outboxTableVerifier.afterSingletonsInstantiated();
        jdbcTemplate.execute("drop table outbox");

        assertThatThrownBy(outboxTableVerifier::afterSingletonsInstantiated).isInstanceOf(MissingOutboxTableException.class);
    }

    private HubtiEvent aReaction() {
        return hubtiEventPublisher.eventsIn("hubti").newLiked()
                .by(UUID.randomUUID().toString(), "Luiza Exemplo")
                .item("spaces", "task", "task-1")
                .shownAs("a tarefa", "Coletas de água", "/spaces/#/tasks/task-1")
                .at(NOW)
                .build();
    }

    private static DriverManagerDataSource dataSource() {
        final var dataSource = new DriverManagerDataSource("jdbc:postgresql://" + POSTGRES.getHost() + ":" + POSTGRES.getMappedPort(5433) + "/hubti",
                "hubti", "hubti");
        dataSource.setDriverClassName("org.postgresql.Driver");
        return dataSource;
    }

    @SuppressWarnings("unchecked")
    private static SendResult<String, String> sendResult() {
        return mock(SendResult.class);
    }
}
