package br.org.itaipuparquetec.common.infrastructure.events.hubti;

import br.org.itaipuparquetec.common.infrastructure.trail.event.UuidV7Generator;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Random;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class HubtiEventPublisherTest {

    private static final Instant NOW = Instant.parse("2026-12-22T09:00:00Z");

    private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
    private final OutboxWriter outboxWriter = mock(OutboxWriter.class);
    private final HubtiEventPublisher hubtiEventPublisher = new HubtiEventPublisher(clock, "reactions", outboxWriter,
            new UuidV7Generator(clock, new Random(3)));

    @Test
    void mustWriteTheSequenceOfTheEventInTheOutboxWithTheIdOfTheEventAsKey() {
        final var hubtiEvent = hubtiEventPublisher.newEventIn("hubti")
                .author("account-1")
                .type("spaces", "task", "reacted")
                .formatter("%s %s %s %s")
                .attribute(1, AttributeType.ACCOUNT, "account-1", "Luiza Exemplo", null)
                .attribute(2, AttributeType.SIMPLE_SENTENCE, null, "curtiu", null)
                .attribute(3, AttributeType.SIMPLE_SENTENCE, null, "a tarefa", null)
                .attribute(4, AttributeType.TASK, "task-1", "Coletas de água", "/spaces/#/tasks/task-1")
                .occurredAt(NOW)
                .build();

        final var eventId = hubtiEventPublisher.publish(hubtiEvent);

        final var captor = ArgumentCaptor.forClass(Object.class);
        verify(outboxWriter, times(6)).write(eq(HubtiTopics.EVENT_RECORDED), eq(eventId.toString()), captor.capture());
        assertThat(captor.getAllValues()).extracting(message -> ((EventRecordedMessage) message).kind())
                .containsExactly("EVENT", "ATTRIBUTE", "ATTRIBUTE", "ATTRIBUTE", "ATTRIBUTE", "ACK");
        assertThat(((EventRecordedMessage) captor.getAllValues().getFirst()).source()).isEqualTo("reactions");
        assertThat(eventId).isEqualTo(hubtiEvent.eventId());
    }

    @Test
    void mustWriteTheVisibilityOfTheEventsWithTheAffectedIdAsKey() {
        hubtiEventPublisher.publishTheVisibilityOf("space-1", "*.*.reacted", true, "hubti");

        final var captor = ArgumentCaptor.forClass(Object.class);
        verify(outboxWriter).write(eq(HubtiTopics.EVENT_VISIBILITY_CHANGED), eq("space-1"), captor.capture());
        final var message = (EventVisibilityChangedMessage) captor.getValue();
        assertThat(message.messageId()).isNotNull();
        assertThat(message).extracting(EventVisibilityChangedMessage::tenant, EventVisibilityChangedMessage::source,
                EventVisibilityChangedMessage::affectedId, EventVisibilityChangedMessage::type, EventVisibilityChangedMessage::hidden,
                EventVisibilityChangedMessage::changedAt).containsExactly("hubti", "reactions", "space-1", "*.*.reacted", true, NOW);
    }

    @Test
    void mustRefuseTheVisibilityOutOfTheContract() {
        assertThatThrownBy(() -> hubtiEventPublisher.publishTheVisibilityOf("space-1", "spaces.task", true, "hubti"))
                .isInstanceOf(InvalidHubtiEventException.class);
        assertThatThrownBy(() -> hubtiEventPublisher.publishTheVisibilityOf(" ", "*.*.reacted", false, "hubti"))
                .isInstanceOf(InvalidHubtiEventException.class);
        verifyNoInteractions(outboxWriter);
    }

    @Test
    void mustWriteTheDeletionOfTheEventWithTheSourceOfTheModule() {
        final var eventId = UUID.fromString("01939a5e-7c00-7a1b-9c3d-2f4e5a6b7c8d");

        hubtiEventPublisher.publishTheDeletionOf(eventId, "nucleo_socio_ambiental_tenant");

        verify(outboxWriter).write(HubtiTopics.EVENT_DELETED, eventId.toString(),
                new EventDeletedMessage(eventId, "nucleo_socio_ambiental_tenant", "reactions", NOW));
    }
}
