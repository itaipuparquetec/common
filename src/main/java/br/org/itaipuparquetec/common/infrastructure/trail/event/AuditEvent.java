package br.org.itaipuparquetec.common.infrastructure.trail.event;

import br.org.itaipuparquetec.common.infrastructure.trail.annotation.Confidential;
import br.org.itaipuparquetec.common.infrastructure.trail.annotation.Internal;
import br.org.itaipuparquetec.common.infrastructure.trail.identity.AuditActorType;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.UUID;

/**
 * Structured audit event built for each use case execution. It is serialized with the classification-aware object
 * mapper, which keeps only classified properties: the metadata of the event is {@link Internal}, the actor is
 * {@link Confidential} (pseudonymized unless {@code audit.cleartext.confidential} is enabled) and the {@code input}
 * keeps the classification of each of its own properties. The use case output is never part of the event (data
 * minimization, ADR-021).
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record AuditEvent(
        @Internal UUID eventId,
        @Internal Instant occurredAt,
        @Internal long durationMillis,
        @Internal String tenant,
        @Internal String actorTenant,
        @Internal String sourceService,
        @Internal String sourceVersion,
        @Internal String traceId,
        @Internal String spanId,
        @Internal String parentSpanId,
        @Internal String useCase,
        @Internal String useCaseVersion,
        @Confidential String actor,
        @Internal AuditActorType actorType,
        @Internal String sid,
        @Internal String jti,
        @Internal AuditResult result,
        @Internal AuditError error,
        @Internal Object input) {
}
