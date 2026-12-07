package br.org.itaipuparquetec.common.infrastructure.trail.sink;

import br.org.itaipuparquetec.common.infrastructure.trail.event.AuditEvent;
import br.org.itaipuparquetec.common.infrastructure.trail.event.OmittedReason;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;

/**
 * Sink that logs the audit event as classification-masked JSON under a dedicated {@code AUDIT} logger, on the
 * standard output of the service, where the log collector of the machine picks it up like any other log line. A
 * line never exceeds {@code audit.max-event-bytes}: beyond it the output is left out, and then the input.
 */
public class Slf4jAuditEventSink implements AuditEventSink {

    private static final Logger AUDIT = LoggerFactory.getLogger("AUDIT");

    private final ObjectMapper auditObjectMapper;
    private final int maxEventBytes;

    public Slf4jAuditEventSink(final ObjectMapper auditObjectMapper, final int maxEventBytes) {
        this.auditObjectMapper = auditObjectMapper;
        this.maxEventBytes = maxEventBytes;
    }

    @Override
    public void publish(final AuditEvent event) {
        if (!AUDIT.isInfoEnabled()) {
            return;
        }
        try {
            AUDIT.info(lineOf(event));
        } catch (final JsonProcessingException exception) {
            AUDIT.error("Could not serialize the audit event of use case {}", event.useCase(), exception);
        }
    }

    private String lineOf(final AuditEvent event) throws JsonProcessingException {
        final var line = auditObjectMapper.writeValueAsString(event);
        if (fits(line)) {
            return line;
        }
        final var withoutOutput = auditObjectMapper.writeValueAsString(event.withoutOutput(OmittedReason.SIZE_LIMIT));
        if (fits(withoutOutput)) {
            return withoutOutput;
        }
        return auditObjectMapper.writeValueAsString(event.withoutOutput(OmittedReason.SIZE_LIMIT)
                .withoutInput(OmittedReason.SIZE_LIMIT));
    }

    private boolean fits(final String line) {
        return line.getBytes(StandardCharsets.UTF_8).length <= maxEventBytes;
    }
}
