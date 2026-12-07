package br.org.itaipuparquetec.common.infrastructure.trail;

import br.org.itaipuparquetec.common.infrastructure.trail.event.UuidV7Generator;
import br.org.itaipuparquetec.common.infrastructure.trail.event.AuditError;
import br.org.itaipuparquetec.common.infrastructure.trail.event.AuditEvent;
import br.org.itaipuparquetec.common.infrastructure.trail.event.AuditOutput;
import br.org.itaipuparquetec.common.infrastructure.trail.event.AuditResult;
import br.org.itaipuparquetec.common.infrastructure.trail.identity.AuditTenantResolver;
import br.org.itaipuparquetec.common.infrastructure.trail.identity.SourceIdentity;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Builds the {@link AuditEvent} of a finished use case execution: a fresh UUIDv7 event id, the tenant in effect,
 * the producing service, the outcome and the output. Besides the instant (UTC), the event carries the date and time of Brasília
 * as people read it, {@code dd/MM/yyyy HH:mm:ss}.
 */
public class AuditEventAssembler {

    private static final DateTimeFormatter OCCURRED_AT_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss").withZone(ZoneId.of("America/Sao_Paulo"));

    private final UuidV7Generator eventIds;
    private final SourceIdentity source;
    private final AuditTenantResolver tenants;

    public AuditEventAssembler(final UuidV7Generator eventIds, final SourceIdentity source,
                               final AuditTenantResolver tenants) {
        this.eventIds = eventIds;
        this.source = source;
        this.tenants = tenants;
    }

    AuditEvent succeeded(final UseCaseExecution execution, final Object output) {
        return assemble(execution, AuditResult.SUCCESS, null, AuditOutput.of(output));
    }

    AuditEvent failed(final UseCaseExecution execution, final Throwable failure) {
        final var error = AuditError.of(failure);
        return assemble(execution, error.category().result(), error, AuditOutput.of(null));
    }

    private AuditEvent assemble(final UseCaseExecution execution, final AuditResult result, final AuditError error,
                                final AuditOutput output) {
        final var actor = execution.actor();
        final var span = execution.span();
        return new AuditEvent(eventIds.next(), execution.startedAt(),
                OCCURRED_AT_FORMAT.format(execution.startedAt()), execution.elapsedMillis(),
                tenants.current(), source.service(),
                span.traceId(), span.spanId(), span.parentSpanId(), execution.useCase(),
                actor.subject(), actor.type(), actor.sid(), actor.jti(),
                result, error, execution.input(), null, output.value(), output.omittedReason());
    }
}
