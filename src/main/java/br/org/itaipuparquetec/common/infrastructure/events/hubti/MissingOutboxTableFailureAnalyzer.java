package br.org.itaipuparquetec.common.infrastructure.events.hubti;

import org.springframework.boot.diagnostics.AbstractFailureAnalyzer;
import org.springframework.boot.diagnostics.FailureAnalysis;

/**
 * Explains in the "APPLICATION FAILED TO START" of the Spring Boot why the module did not start and how to create the
 * table {@code outbox}.
 */
public class MissingOutboxTableFailureAnalyzer extends AbstractFailureAnalyzer<MissingOutboxTableException> {

    @Override
    protected FailureAnalysis analyze(final Throwable rootFailure, final MissingOutboxTableException cause) {
        final var description = "The events of the Hubti are on (hubti.events.enabled=true), but the table 'outbox' does not exist in the "
                + "schema of the module. Each event is written in this table, in the transaction of the action, before going to Kafka.";
        return new FailureAnalysis(description, MissingOutboxTableException.howToCreateTheTable(), cause);
    }
}
