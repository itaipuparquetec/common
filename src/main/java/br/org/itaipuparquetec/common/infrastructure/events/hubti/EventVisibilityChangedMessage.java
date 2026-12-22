package br.org.itaipuparquetec.common.infrastructure.events.hubti;

import java.time.Instant;
import java.util.UUID;

/**
 * Message of the topic {@code hubti.event-visibility-changed} (RF 17.10): hide, or show again, the events of one type
 * (whole or with {@code *} in whole words) that affected an id; the most recent {@code changedAt} wins (RSF 17.10.2).
 */
public record EventVisibilityChangedMessage(UUID messageId,
                                            String tenant,
                                            String source,
                                            String affectedId,
                                            String type,
                                            boolean hidden,
                                            Instant changedAt) {
}
