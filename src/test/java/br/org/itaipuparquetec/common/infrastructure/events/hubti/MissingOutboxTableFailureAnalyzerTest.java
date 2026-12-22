package br.org.itaipuparquetec.common.infrastructure.events.hubti;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.BeanCreationException;

import static org.assertj.core.api.Assertions.assertThat;

class MissingOutboxTableFailureAnalyzerTest {

    @Test
    void mustTellTheDeveloperWhereTheScriptIsAndWhereTheMigrationGoes() {
        final var missingOutboxTableException = new MissingOutboxTableException();

        final var failureAnalysis = new MissingOutboxTableFailureAnalyzer()
                .analyze(new BeanCreationException("outboxTableVerifier", "failed", missingOutboxTableException));

        assertThat(failureAnalysis.getDescription()).contains("hubti.events.enabled=true", "table 'outbox' does not exist");
        assertThat(failureAnalysis.getAction()).contains("hubti-events/outbox.sql", MissingOutboxTableException.SCRIPT_URL,
                "src/main/resources/db/migrations", "hubti.events.enabled=false");
        assertThat(failureAnalysis.getCause()).isSameAs(missingOutboxTableException);
        assertThat(missingOutboxTableException).hasMessageContaining("hubti-events/outbox.sql").hasMessageContaining(MissingOutboxTableException.SCRIPT_URL);
    }
}
