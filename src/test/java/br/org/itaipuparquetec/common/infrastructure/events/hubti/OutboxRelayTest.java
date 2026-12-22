package br.org.itaipuparquetec.common.infrastructure.events.hubti;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OutboxRelayTest {

    private static final UUID FIRST = UUID.fromString("01939a5e-7c00-7a1b-9c3d-000000000001");
    private static final UUID SECOND = UUID.fromString("01939a5e-7c00-7a1b-9c3d-000000000002");

    private final JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
    private final TransactionTemplate transactionTemplate = mock(TransactionTemplate.class);
    @SuppressWarnings("unchecked")
    private final KafkaTemplate<String, String> kafkaTemplate = mock(KafkaTemplate.class);
    private final OutboxRelay outboxRelay = new OutboxRelay(100, Duration.ofSeconds(10), jdbcTemplate, transactionTemplate, kafkaTemplate);
    private final Logger logger = (Logger) LoggerFactory.getLogger(OutboxRelay.class);
    private final ListAppender<ILoggingEvent> listAppender = new ListAppender<>();

    @BeforeEach
    void captureTheLogs() {
        listAppender.start();
        logger.addAppender(listAppender);
    }

    @AfterEach
    void releaseTheLogs() {
        logger.detachAppender(listAppender);
    }

    @Test
    void mustPublishTheMessagesInTheOrderOfWritingAndDeleteEachOneAfterTheConfirmation() {
        runningTheTransaction();
        holdingTheLock(true);
        theOutboxHas(message(FIRST, "{\"kind\":\"EVENT\"}"), message(SECOND, "{\"kind\":\"ACK\"}"));
        when(kafkaTemplate.send(any(), any(), any())).thenReturn(CompletableFuture.completedFuture(sendResult()));

        final var published = outboxRelay.relayInTheCurrentTenant();

        assertThat(published).isEqualTo(2);
        final var inOrder = inOrder(kafkaTemplate, jdbcTemplate);
        inOrder.verify(kafkaTemplate).send(HubtiTopics.EVENT_RECORDED, "event-1", "{\"kind\":\"EVENT\"}");
        inOrder.verify(jdbcTemplate).update(OutboxRelay.DELETE, FIRST);
        inOrder.verify(kafkaTemplate).send(HubtiTopics.EVENT_RECORDED, "event-1", "{\"kind\":\"ACK\"}");
        inOrder.verify(jdbcTemplate).update(OutboxRelay.DELETE, SECOND);
        verify(jdbcTemplate).query(eq(OutboxRelay.SELECT), any(RowMapper.class), eq(100));
    }

    @ParameterizedTest
    @MethodSource("failures")
    void mustStopTheBatchAtTheFirstFailureToKeepTheOrder(final CompletableFuture<SendResult<String, String>> failure) {
        runningTheTransaction();
        holdingTheLock(true);
        theOutboxHas(message(FIRST, "{}"), message(SECOND, "{}"));
        when(kafkaTemplate.send(any(), any(), any())).thenReturn(failure);

        final var published = outboxRelay.relayInTheCurrentTenant();

        assertThat(published).isZero();
        verify(kafkaTemplate).send(any(), any(), any());
        verify(jdbcTemplate, never()).update(any(String.class), any(Object.class));
        assertThatTheFailureWasLoggedWithoutThePayload();
    }

    @Test
    void mustCountOnlyTheMessagesPublishedBeforeTheFailure() {
        runningTheTransaction();
        holdingTheLock(true);
        theOutboxHas(message(FIRST, "{\"kind\":\"EVENT\"}"), message(SECOND, "{\"kind\":\"ACK\"}"));
        when(kafkaTemplate.send(any(), any(), any()))
                .thenReturn(CompletableFuture.completedFuture(sendResult()))
                .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("broker down")));

        final var published = outboxRelay.relayInTheCurrentTenant();

        assertThat(published).isEqualTo(1);
        verify(jdbcTemplate).update(OutboxRelay.DELETE, FIRST);
        verify(jdbcTemplate, never()).update(OutboxRelay.DELETE, SECOND);
    }

    @Test
    void mustKeepTheInterruptionOfTheThread() throws Exception {
        runningTheTransaction();
        holdingTheLock(true);
        theOutboxHas(message(FIRST, "{}"));
        @SuppressWarnings("unchecked") final CompletableFuture<SendResult<String, String>> interrupted = mock(CompletableFuture.class);
        when(interrupted.get(anyLong(), any(TimeUnit.class))).thenThrow(new InterruptedException("stop"));
        when(kafkaTemplate.send(any(), any(), any())).thenReturn(interrupted);

        final var published = outboxRelay.relayInTheCurrentTenant();

        assertThat(published).isZero();
        assertThat(Thread.interrupted()).isTrue();
        assertThatTheFailureWasLoggedWithoutThePayload();
    }

    @Test
    void mustWaitForTheConfirmationOnlyUpToTheTimeout() throws Exception {
        runningTheTransaction();
        holdingTheLock(true);
        theOutboxHas(message(FIRST, "{}"));
        @SuppressWarnings("unchecked") final CompletableFuture<SendResult<String, String>> slow = mock(CompletableFuture.class);
        when(slow.get(10_000L, TimeUnit.MILLISECONDS)).thenThrow(new TimeoutException("slow"));
        when(kafkaTemplate.send(any(), any(), any())).thenReturn(slow);

        assertThat(outboxRelay.relayInTheCurrentTenant()).isZero();
        verify(slow).get(10_000L, TimeUnit.MILLISECONDS);
    }

    @Test
    void mustNotRelayWhenAnotherInstanceHoldsTheLock() {
        runningTheTransaction();
        holdingTheLock(false);

        final var published = outboxRelay.relayInTheCurrentTenant();

        assertThat(published).isZero();
        verify(jdbcTemplate, never()).query(any(String.class), any(RowMapper.class), any(Object.class));
    }

    @Test
    void mustCountNothingWhenTheTransactionReturnsNothing() {
        assertThat(outboxRelay.relayInTheCurrentTenant()).isZero();
    }

    @Test
    void mustReadEachRowOfTheOutbox() throws SQLException {
        runningTheTransaction();
        holdingTheLock(true);
        final var resultSet = mock(ResultSet.class);
        when(resultSet.getObject("id", UUID.class)).thenReturn(FIRST);
        when(resultSet.getString("topic")).thenReturn(HubtiTopics.EVENT_DELETED);
        when(resultSet.getString("message_key")).thenReturn("event-9");
        when(resultSet.getString("payload")).thenReturn("{\"eventId\":\"x\"}");
        when(jdbcTemplate.query(eq(OutboxRelay.SELECT), any(RowMapper.class), eq(100))).thenAnswer(invocation -> {
            final RowMapper<?> rowMapper = invocation.getArgument(1);
            return List.of(rowMapper.mapRow(resultSet, 1));
        });
        when(kafkaTemplate.send(any(), any(), any())).thenReturn(CompletableFuture.completedFuture(sendResult()));

        outboxRelay.relayInTheCurrentTenant();

        verify(kafkaTemplate).send(HubtiTopics.EVENT_DELETED, "event-9", "{\"eventId\":\"x\"}");
    }

    static Stream<Arguments> failures() {
        return Stream.of(
                Arguments.of(CompletableFuture.failedFuture(new IllegalStateException("broker down"))),
                Arguments.of(CompletableFuture.failedFuture(new ExecutionException("broker", new RuntimeException()))));
    }

    private void assertThatTheFailureWasLoggedWithoutThePayload() {
        assertThat(listAppender.list).singleElement().satisfies(event -> {
            assertThat(event.getLevel()).isEqualTo(Level.ERROR);
            assertThat(event.getKeyValuePairs()).extracting(pair -> pair.key).containsExactly("outboxId", "topic");
            assertThat(event.getFormattedMessage()).doesNotContain("{");
        });
    }

    @SuppressWarnings("unchecked")
    private void runningTheTransaction() {
        when(transactionTemplate.execute(any())).thenAnswer(invocation -> {
            final TransactionCallback<Integer> callback = invocation.getArgument(0);
            return callback.doInTransaction(mock(TransactionStatus.class));
        });
    }

    private void holdingTheLock(final boolean held) {
        when(jdbcTemplate.queryForObject(OutboxRelay.LOCK, Boolean.class)).thenReturn(held);
    }

    @SuppressWarnings("unchecked")
    private void theOutboxHas(final OutboxRelay.OutboxMessage... messages) {
        when(jdbcTemplate.query(eq(OutboxRelay.SELECT), any(RowMapper.class), eq(100))).thenReturn(List.of(messages));
    }

    private static OutboxRelay.OutboxMessage message(final UUID id, final String payload) {
        return new OutboxRelay.OutboxMessage(id, HubtiTopics.EVENT_RECORDED, "event-1", payload);
    }

    @SuppressWarnings("unchecked")
    private static SendResult<String, String> sendResult() {
        return mock(SendResult.class);
    }
}
