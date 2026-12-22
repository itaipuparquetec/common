package br.org.itaipuparquetec.common.infrastructure.events.hubti;

/**
 * The event, or one of its parts, breaks a rule of RF 17.1.
 */
public class InvalidHubtiEventException extends IllegalArgumentException {

    public InvalidHubtiEventException(final String message) {
        super(message);
    }
}
