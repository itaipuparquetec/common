package br.org.itaipuparquetec.common.infrastructure.events.hubti;

/**
 * Writes a message in the table {@code outbox} of the producer, in the transaction of the action, to be published in
 * Kafka by the {@link OutboxRelay} in the order of writing.
 */
public interface OutboxWriter {

    void write(String topic, String key, Object message);
}
