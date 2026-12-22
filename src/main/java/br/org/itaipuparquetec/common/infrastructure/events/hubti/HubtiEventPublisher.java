package br.org.itaipuparquetec.common.infrastructure.events.hubti;

import br.org.itaipuparquetec.common.infrastructure.trail.event.UuidV7Generator;

import java.time.Clock;
import java.util.UUID;

/**
 * Entry point of the producers: builds the events of the module and writes them in the outbox, in the transaction of
 * the action. The {@code source} is the {@code spring.application.name} of the module.
 */
public class HubtiEventPublisher {

    private final Clock clock;
    private final String source;
    private final OutboxWriter outboxWriter;
    private final UuidV7Generator uuidV7Generator;

    public HubtiEventPublisher(final Clock clock,
                               final String source,
                               final OutboxWriter outboxWriter,
                               final UuidV7Generator uuidV7Generator) {
        this.clock = clock;
        this.source = source;
        this.outboxWriter = outboxWriter;
        this.uuidV7Generator = uuidV7Generator;
    }

    /**
     * The catalog of the events of the Hubti in the tenant, e.g. {@code eventsIn(tenant).newTaskCompleted()}.
     */
    public HubtiEventCatalog eventsIn(final String tenant) {
        return new HubtiEventCatalog(uuidV7Generator, source, tenant);
    }

    public UUID publish(final HubtiEvent hubtiEvent) {
        final var key = hubtiEvent.eventId().toString();
        hubtiEvent.messages().forEach(message -> outboxWriter.write(HubtiTopics.EVENT_RECORDED, key, message));
        return hubtiEvent.eventId();
    }

    public void publishTheDeletionOf(final UUID eventId, final String tenant) {
        final var message = new EventDeletedMessage(eventId, tenant, source, clock.instant());
        outboxWriter.write(HubtiTopics.EVENT_DELETED, eventId.toString(), message);
    }

    /**
     * Hides ({@code hidden = true}) or shows again the events of one type that affected an id (RF 17.10); one request
     * per type, e.g. {@code spaces.topic.*} or {@code *.*.reacted}.
     */
    public void publishTheVisibilityOf(final String affectedId, final String typePattern, final boolean hidden, final String tenant) {
        HubtiEventValidation.requireText("affectedId", affectedId, HubtiEventValidation.MAX_ID);
        HubtiEventValidation.requireTypePattern("type", typePattern);
        final var message = new EventVisibilityChangedMessage(uuidV7Generator.next(), tenant, source, affectedId, typePattern, hidden, clock.instant());
        outboxWriter.write(HubtiTopics.EVENT_VISIBILITY_CHANGED, affectedId, message);
    }
}
