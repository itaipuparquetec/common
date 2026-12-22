package br.org.itaipuparquetec.common.infrastructure.events.hubti;

import java.time.Instant;
import java.util.UUID;

/**
 * Message of the topic {@code hubti.event-deleted}: the module that recorded the event asks to delete it.
 */
public record EventDeletedMessage(UUID eventId, String tenant, String source, Instant occurredAt) {
}
