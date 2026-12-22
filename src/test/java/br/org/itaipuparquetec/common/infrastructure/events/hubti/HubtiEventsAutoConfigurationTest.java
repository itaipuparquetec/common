package br.org.itaipuparquetec.common.infrastructure.events.hubti;

import br.org.itaipuparquetec.common.application.services.TenantIdentifierService;
import br.org.itaipuparquetec.common.infrastructure.multitenancy.providers.PostgreSQLMigrationServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.kafka.KafkaProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class HubtiEventsAutoConfigurationTest {

    private final ApplicationContextRunner applicationContextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(HubtiEventsAutoConfiguration.class))
            .withPropertyValues("spring.application.name=reactions")
            .withBean(JdbcTemplate.class, () -> mock(JdbcTemplate.class))
            .withBean(KafkaProperties.class, KafkaProperties::new)
            .withBean(PlatformTransactionManager.class, () -> mock(PlatformTransactionManager.class));

    @Test
    void mustRegisterThePublisherAndTheRelayWhenEnabled() {
        applicationContextRunner.withPropertyValues("hubti.events.enabled=true").run(context -> {
            assertThat(context.getBean(HubtiEventPublisher.class).newEventIn("hubti")).isNotNull();
            final var kafkaTemplate = ReflectionTestUtils.getField(context.getBean(OutboxRelay.class), "kafkaTemplate");
            assertThat(ReflectionTestUtils.getField(kafkaTemplate, "observationEnabled")).isEqualTo(true);
            assertThat(context).doesNotHaveBean(OutboxRelayJob.class);
            assertThat(context.getBean(HubtiEventsProperties.class))
                    .isEqualTo(new HubtiEventsProperties(true, 100, Duration.ofSeconds(10)));
        });
    }

    @Test
    void mustRelayInEachTenantWhenTheModuleIsMultitenant() {
        applicationContextRunner.withPropertyValues("hubti.events.enabled=true")
                .withBean(TenantIdentifierService.class, () -> mock(TenantIdentifierService.class))
                .withBean(PostgreSQLMigrationServiceImpl.class, () -> mock(PostgreSQLMigrationServiceImpl.class))
                .run(context -> assertThat(context.getBean(OutboxRelayJob.class)).isNotNull());
    }

    @Test
    void mustRegisterNothingWhenDisabled() {
        applicationContextRunner.run(context -> {
            assertThat(context).doesNotHaveBean(HubtiEventPublisher.class);
            assertThat(context).doesNotHaveBean(OutboxRelay.class);
        });
    }
}
