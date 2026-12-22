package br.org.itaipuparquetec.common.infrastructure.events.hubti;

import br.org.itaipuparquetec.common.application.services.TenantIdentifierService;
import br.org.itaipuparquetec.common.infrastructure.multitenancy.providers.PostgreSQLMigrationServiceImpl;
import br.org.itaipuparquetec.common.infrastructure.trail.event.UuidV7Generator;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.kafka.KafkaAutoConfiguration;
import org.springframework.boot.autoconfigure.kafka.KafkaProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.security.SecureRandom;
import java.time.Clock;

/**
 * The events SDK of the Hubti for the producers (RF 17.1, RF 17.4): {@link HubtiEventPublisher} writes in the
 * {@code outbox} of the module and {@link OutboxRelayJob} publishes it in Kafka, in each tenant. Activated by
 * {@code hubti.events.enabled=true}; the producer creates the table {@code outbox} with {@code hubti-events/outbox.sql},
 * or the module does not start ({@link OutboxTableVerifier}).
 */
@AutoConfiguration(after = KafkaAutoConfiguration.class)
@ConditionalOnProperty(prefix = "hubti.events", name = "enabled", havingValue = "true")
@EnableConfigurationProperties(HubtiEventsProperties.class)
@EnableScheduling
public class HubtiEventsAutoConfiguration {

    @Bean
    public HubtiEventPublisher hubtiEventPublisher(final Environment environment, final JdbcTemplate jdbcTemplate) {
        final var uuidV7Generator = new UuidV7Generator(Clock.systemUTC(), new SecureRandom());
        final var objectMapper = new ObjectMapper().findAndRegisterModules().disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        final var outboxWriter = new OutboxWriterJdbc(Clock.systemUTC(), jdbcTemplate, objectMapper, uuidV7Generator);
        return new HubtiEventPublisher(Clock.systemUTC(), environment.getRequiredProperty("spring.application.name"), outboxWriter, uuidV7Generator);
    }

    @Bean
    public OutboxTableVerifier outboxTableVerifier(final JdbcTemplate jdbcTemplate) {
        return new OutboxTableVerifier(jdbcTemplate);
    }

    @Bean
    public OutboxRelay outboxRelay(final HubtiEventsProperties hubtiEventsProperties,
                                   final JdbcTemplate jdbcTemplate,
                                   final KafkaProperties kafkaProperties,
                                   final PlatformTransactionManager platformTransactionManager) {
        final var producerProperties = kafkaProperties.buildProducerProperties(null);
        final var producerFactory = new DefaultKafkaProducerFactory<>(producerProperties, new StringSerializer(), new StringSerializer());
        final var kafkaTemplate = new KafkaTemplate<>(producerFactory);
        kafkaTemplate.setObservationEnabled(true);
        return new OutboxRelay(hubtiEventsProperties.relayBatchSize(), hubtiEventsProperties.relaySendTimeout(), jdbcTemplate,
                new TransactionTemplate(platformTransactionManager), kafkaTemplate);
    }

    @Bean
    @ConditionalOnBean({PostgreSQLMigrationServiceImpl.class, TenantIdentifierService.class})
    public OutboxRelayJob outboxRelayJob(final OutboxRelay outboxRelay,
                                         final TenantIdentifierService tenantIdentifierService,
                                         final PostgreSQLMigrationServiceImpl postgreSQLMigrationServiceImpl) {
        return new OutboxRelayJob(outboxRelay, postgreSQLMigrationServiceImpl::listTenants, tenantIdentifierService);
    }
}
