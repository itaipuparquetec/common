package br.org.itaipuparquetec.common.infrastructure.events.hubti;

import br.org.itaipuparquetec.common.infrastructure.events.hubti.EventRecordedMessage.EventAttribute;
import br.org.itaipuparquetec.common.infrastructure.events.hubti.EventRecordedMessage.EventHeader;
import br.org.itaipuparquetec.common.infrastructure.trail.event.UuidV7Generator;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * An event of the Hubti (RF 17.1), validated and ready to be written in the outbox as the sequence of the topic
 * {@code hubti.event-recorded}: the {@code EVENT}, one {@code ATTRIBUTE} for each attribute and the {@code ACK}.
 */
public final class HubtiEvent {

    private final UUID eventId;
    private final String tenant;
    private final EventHeader header;
    private final List<EventAttribute> attributes;

    private HubtiEvent(final UUID eventId, final String tenant, final EventHeader header, final List<EventAttribute> attributes) {
        this.eventId = eventId;
        this.tenant = tenant;
        this.header = header;
        this.attributes = List.copyOf(attributes);
    }

    static Builder builder(final UuidV7Generator uuidV7Generator, final String source, final String tenant) {
        return new Builder(uuidV7Generator, source, tenant);
    }

    public UUID eventId() {
        return eventId;
    }

    public Stream<EventRecordedMessage> messages() {
        final var event = Stream.of(EventRecordedMessage.ofTheEvent(header, eventId, tenant));
        final var parts = IntStream.range(0, attributes.size())
                .mapToObj(position -> EventRecordedMessage.ofTheAttribute(attributes.get(position), position + 1, eventId, tenant));
        final var ack = Stream.of(EventRecordedMessage.ofTheAck(attributes.size(), eventId, tenant));
        return Stream.concat(Stream.concat(event, parts), ack);
    }

    /**
     * The raw builder behind the builders of the catalog ({@link HubtiEventCatalog}): {@code author}, {@code type},
     * {@code formatter}, {@code occurredAt} and 1 to 20 attributes are required; {@code badge}, {@code color} and
     * {@code hidden} are optional. Not public, so every event of the Hubti comes from an event of the catalog.
     */
    static final class Builder {

        private final String source;
        private final String tenant;
        private final UuidV7Generator uuidV7Generator;
        private final List<EventAttribute> attributes = new ArrayList<>();
        private String authorId;
        private String type;
        private String badge;
        private String color;
        private boolean hidden;
        private String formatter;
        private Instant occurredAt;

        private Builder(final UuidV7Generator uuidV7Generator, final String source, final String tenant) {
            this.uuidV7Generator = uuidV7Generator;
            this.source = source;
            this.tenant = tenant;
        }

        public Builder author(final String authorId) {
            this.authorId = authorId;
            return this;
        }

        public Builder type(final String module, final String object, final String action) {
            this.type = HubtiEventValidation.requireWord("module", module) + "."
                    + HubtiEventValidation.requireWord("object", object) + "."
                    + HubtiEventValidation.requireWord("action", action);
            return this;
        }

        public Builder badge(final String badge) {
            this.badge = badge;
            return this;
        }

        public Builder color(final String color) {
            this.color = color;
            return this;
        }

        public Builder hidden(final boolean hidden) {
            this.hidden = hidden;
            return this;
        }

        public Builder formatter(final String formatter) {
            this.formatter = formatter;
            return this;
        }

        public Builder occurredAt(final Instant occurredAt) {
            this.occurredAt = occurredAt;
            return this;
        }

        public Builder attribute(final int order, final String attributeType, final String id, final String labelToView, final String url) {
            attributes.add(new EventAttribute(order, attributeType, id, labelToView, url));
            return this;
        }

        public Builder context(final String attributeType, final String id, final String labelToView) {
            attributes.add(new EventAttribute(null, attributeType, id, labelToView, null));
            return this;
        }

        public HubtiEvent build() {
            final var header = new EventHeader(
                    HubtiEventValidation.requireText("source", source, HubtiEventValidation.MAX_ATTRIBUTE_TYPE),
                    HubtiEventValidation.requireText("author", authorId, HubtiEventValidation.MAX_ID),
                    HubtiEventValidation.requireType(type),
                    HubtiEventValidation.requireBadgeOrNull(badge),
                    HubtiEventValidation.requireColorOrNull(color),
                    hidden,
                    formatter,
                    Objects.requireNonNull(occurredAt, "Invalid occurredAt 'null': expected the moment of the action"));
            HubtiEventValidation.requireText("tenant", tenant, HubtiEventValidation.MAX_ID);
            requireAttributes();
            return new HubtiEvent(uuidV7Generator.next(), tenant, header, attributes);
        }

        private void requireAttributes() {
            HubtiEventValidation.requireAttributeCount(attributes.size());
            attributes.forEach(Builder::requireAttribute);
            final var orders = attributes.stream()
                    .map(EventAttribute::order)
                    .filter(Objects::nonNull)
                    .sorted(Comparator.naturalOrder())
                    .toList();
            HubtiEventValidation.requireFormatter(formatter, orders);
        }

        private static void requireAttribute(final EventAttribute attribute) {
            HubtiEventValidation.requireAttributeType(attribute.type());
            HubtiEventValidation.requireTextOrNull("id", attribute.id(), HubtiEventValidation.MAX_ID);
            HubtiEventValidation.requireText("labelToView", attribute.labelToView(), HubtiEventValidation.MAX_LABEL);
            HubtiEventValidation.requireTextOrNull("url", attribute.url(), HubtiEventValidation.MAX_URL);
        }
    }
}
