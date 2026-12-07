package br.org.itaipuparquetec.common.infrastructure.trail.identity;

/**
 * Identifies the service that produces the audit events.
 *
 * @param service the {@code spring.application.name}
 */
public record SourceIdentity(String service) {
}
