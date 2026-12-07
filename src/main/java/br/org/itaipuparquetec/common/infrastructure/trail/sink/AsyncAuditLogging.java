package br.org.itaipuparquetec.common.infrastructure.trail.sink;

import ch.qos.logback.classic.AsyncAppender;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.Appender;
import org.slf4j.ILoggerFactory;

import java.util.Iterator;

/**
 * Writes the {@code AUDIT} log lines asynchronously, so the request does not wait for the output of the line: the
 * events go through a queue to the first appender of the root logger (the console of the service). Nothing is
 * discarded: when the queue is full, the request waits, and the queue is drained when the context closes.
 */
public final class AsyncAuditLogging implements AutoCloseable {

    static final String AUDIT_LOGGER = "AUDIT";
    static final int QUEUE_SIZE = 8192;
    private static final String APPENDER_NAME = "AUDIT_ASYNC";

    private final Logger auditLogger;
    private final AsyncAppender asyncAppender;

    private AsyncAuditLogging(final Logger auditLogger, final AsyncAppender asyncAppender) {
        this.auditLogger = auditLogger;
        this.asyncAppender = asyncAppender;
    }

    /**
     * @param loggerFactory the logger factory of the service
     * @return the asynchronous logging, or one that changes nothing when the logging is not Logback
     */
    public static AsyncAuditLogging of(final ILoggerFactory loggerFactory) {
        if (loggerFactory instanceof LoggerContext loggerContext) {
            return attachTo(loggerContext);
        }
        return new AsyncAuditLogging(null, null);
    }

    /**
     * @param loggerContext the Logback context of the service
     * @return the asynchronous logging, or one that changes nothing when the root logger has no appender
     */
    public static AsyncAuditLogging attachTo(final LoggerContext loggerContext) {
        final Iterator<Appender<ILoggingEvent>> rootAppenders =
                loggerContext.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME).iteratorForAppenders();
        if (!rootAppenders.hasNext()) {
            return new AsyncAuditLogging(null, null);
        }
        final var asyncAppender = asyncAppenderOf(loggerContext, rootAppenders.next());
        final var auditLogger = loggerContext.getLogger(AUDIT_LOGGER);
        auditLogger.addAppender(asyncAppender);
        auditLogger.setAdditive(false);
        return new AsyncAuditLogging(auditLogger, asyncAppender);
    }

    private static AsyncAppender asyncAppenderOf(final LoggerContext loggerContext,
                                                 final Appender<ILoggingEvent> consoleAppender) {
        final var asyncAppender = new AsyncAppender();
        asyncAppender.setContext(loggerContext);
        asyncAppender.setName(APPENDER_NAME);
        asyncAppender.setQueueSize(QUEUE_SIZE);
        asyncAppender.setDiscardingThreshold(0);
        asyncAppender.setNeverBlock(false);
        asyncAppender.addAppender(consoleAppender);
        asyncAppender.start();
        return asyncAppender;
    }

    @Override
    public void close() {
        if (asyncAppender == null) {
            return;
        }
        auditLogger.setAdditive(true);
        auditLogger.detachAppender(asyncAppender);
        asyncAppender.stop();
    }
}
