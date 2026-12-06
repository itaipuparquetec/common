package br.org.itaipuparquetec.common.infrastructure.trail.tracing;

/**
 * Opens one span per use case execution, as a child of the span in effect (W3C Trace Context).
 */
public interface UseCaseTracing {

    TraceSpan open(String useCaseName);
}
