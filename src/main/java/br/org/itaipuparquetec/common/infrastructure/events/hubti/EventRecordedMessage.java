package br.org.itaipuparquetec.common.infrastructure.events.hubti;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.UUID;

/**
 * One part of the sequence of the topic {@code hubti.event-recorded}: the event ({@code EVENT}), one attribute
 * ({@code ATTRIBUTE}) or the end of the event ({@code ACK}). The {@code type} is the type of the event in the
 * {@code EVENT} part and the type of the attribute in the {@code ATTRIBUTE} part.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record EventRecordedMessage(String kind,
                                   UUID eventId,
                                   String tenant,
                                   String source,
                                   String authorId,
                                   String type,
                                   String badge,
                                   String color,
                                   Boolean hidden,
                                   String formatter,
                                   Instant occurredAt,
                                   Integer index,
                                   Integer order,
                                   String id,
                                   String labelToView,
                                   String url,
                                   Integer attributeCount) {

    public static final String KIND_EVENT = "EVENT";
    public static final String KIND_ATTRIBUTE = "ATTRIBUTE";
    public static final String KIND_ACK = "ACK";

    public static EventRecordedMessage ofTheEvent(final EventHeader header, final UUID eventId, final String tenant) {
        return new EventRecordedMessage(KIND_EVENT, eventId, tenant, header.source(), header.authorId(), header.type(),
                header.badge(), header.color(), header.hidden(), header.formatter(), header.occurredAt(),
                null, null, null, null, null, null);
    }

    public static EventRecordedMessage ofTheAttribute(final EventAttribute attribute,
                                                      final int index,
                                                      final UUID eventId,
                                                      final String tenant) {
        return new EventRecordedMessage(KIND_ATTRIBUTE, eventId, tenant, null, null, attribute.type(), null, null, null,
                null, null, index, attribute.order(), attribute.id(), attribute.labelToView(), attribute.url(), null);
    }

    public static EventRecordedMessage ofTheAck(final int attributeCount, final UUID eventId, final String tenant) {
        return new EventRecordedMessage(KIND_ACK, eventId, tenant, null, null, null, null, null, null, null, null,
                null, null, null, null, null, attributeCount);
    }

    @JsonIgnore
    public boolean isTheEvent() {
        return KIND_EVENT.equals(kind);
    }

    @JsonIgnore
    public boolean isAnAttribute() {
        return KIND_ATTRIBUTE.equals(kind);
    }

    @JsonIgnore
    public boolean isTheAck() {
        return KIND_ACK.equals(kind);
    }

    /**
     * The data of the event, without the attributes.
     */
    public record EventHeader(String source,
                              String authorId,
                              String type,
                              String badge,
                              String color,
                              Boolean hidden,
                              String formatter,
                              Instant occurredAt) {
    }

    /**
     * One attribute of the event; without {@code order} it is a context attribute.
     */
    public record EventAttribute(Integer order, String type, String id, String labelToView, String url) {
    }
}
