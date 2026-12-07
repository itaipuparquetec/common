package br.org.itaipuparquetec.common.infrastructure.trail.event;

/**
 * Why the {@code input} or the {@code output} of an event was left out of the audit trail.
 */
public enum OmittedReason {
    /** The serialized event exceeded {@code audit.max-event-bytes}. */
    SIZE_LIMIT,
    /** The output is a stream, which can be read only once: reading it would take it from the caller. */
    STREAM
}
