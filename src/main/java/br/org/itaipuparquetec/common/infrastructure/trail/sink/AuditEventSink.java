package br.org.itaipuparquetec.common.infrastructure.trail.sink;

import br.org.itaipuparquetec.common.infrastructure.trail.event.AuditEvent;

/**
 * Destination of audit events.
 */
public interface AuditEventSink {
    void publish(AuditEvent event);
}
