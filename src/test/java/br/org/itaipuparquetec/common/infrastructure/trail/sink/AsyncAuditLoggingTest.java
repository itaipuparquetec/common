package br.org.itaipuparquetec.common.infrastructure.trail.sink;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.util.LogbackMDCAdapter;
import ch.qos.logback.core.read.ListAppender;
import org.junit.jupiter.api.Test;
import org.slf4j.ILoggerFactory;

import static org.assertj.core.api.Assertions.assertThat;

class AsyncAuditLoggingTest {

    @Test
    void writesTheAuditLinesThroughTheAppenderOfTheRootLoggerAsynchronously() {
        final var loggerContext = new LoggerContext();
        final var consoleAppender = consoleAppenderOf(loggerContext);

        try (var asyncAuditLogging = AsyncAuditLogging.attachTo(loggerContext)) {
            loggerContext.getLogger(AsyncAuditLogging.AUDIT_LOGGER).info("{\"useCase\":\"Register\"}");
            assertThat(asyncAuditLogging).isNotNull();
            assertThat(loggerContext.getLogger(AsyncAuditLogging.AUDIT_LOGGER).isAdditive()).isFalse();
        }

        assertThat(consoleAppender.list).extracting(ILoggingEvent::getFormattedMessage)
                .containsExactly("{\"useCase\":\"Register\"}");
        assertThat(loggerContext.getLogger(AsyncAuditLogging.AUDIT_LOGGER).isAdditive()).isTrue();
    }

    @Test
    void changesNothingWhenTheRootLoggerHasNoAppender() {
        final var loggerContext = new LoggerContext();

        try (var ignored = AsyncAuditLogging.attachTo(loggerContext)) {
            assertThat(loggerContext.getLogger(AsyncAuditLogging.AUDIT_LOGGER).isAdditive()).isTrue();
        }
    }

    @Test
    void changesNothingWhenTheLoggingIsNotLogback() {
        final ILoggerFactory otherLoggerFactory = name -> null;

        try (var asyncAuditLogging = AsyncAuditLogging.of(otherLoggerFactory)) {
            assertThat(asyncAuditLogging).isNotNull();
        }
    }

    @Test
    void attachesToTheLogbackContextOfTheService() {
        final var loggerContext = new LoggerContext();
        consoleAppenderOf(loggerContext);

        try (var ignored = AsyncAuditLogging.of(loggerContext)) {
            assertThat(loggerContext.getLogger(AsyncAuditLogging.AUDIT_LOGGER).isAdditive()).isFalse();
        }
    }

    private static ListAppender<ILoggingEvent> consoleAppenderOf(final LoggerContext loggerContext) {
        loggerContext.setMDCAdapter(new LogbackMDCAdapter());
        loggerContext.start();
        final var consoleAppender = new ListAppender<ILoggingEvent>();
        consoleAppender.setContext(loggerContext);
        consoleAppender.start();
        final Logger rootLogger = loggerContext.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
        rootLogger.addAppender(consoleAppender);
        return consoleAppender;
    }
}
