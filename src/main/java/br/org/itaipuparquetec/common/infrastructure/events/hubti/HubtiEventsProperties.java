package br.org.itaipuparquetec.common.infrastructure.events.hubti;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

/**
 * {@code hubti.events.*}: the events SDK is on with {@code enabled=true}; the relay publishes up to
 * {@code relayBatchSize} messages per tenant, waiting up to {@code relaySendTimeout} for each confirmation of Kafka.
 */
@ConfigurationProperties(prefix = "hubti.events")
public record HubtiEventsProperties(boolean enabled,
                                    @DefaultValue("100") int relayBatchSize,
                                    @DefaultValue("10s") Duration relaySendTimeout) {
}
