package br.org.itaipuparquetec.common.infrastructure.trail;

import br.org.itaipuparquetec.common.application.services.TenantIdentifierService;
import br.org.itaipuparquetec.common.infrastructure.trail.identity.AuditTenantResolver;
import br.org.itaipuparquetec.common.infrastructure.trail.identity.RecordingTenantIdentifierService;
import br.org.itaipuparquetec.common.infrastructure.trail.identity.SourceIdentity;
import br.org.itaipuparquetec.common.infrastructure.trail.sink.AuditEventSink;
import br.org.itaipuparquetec.common.infrastructure.trail.sink.Slf4jAuditEventSink;
import br.org.itaipuparquetec.common.infrastructure.trail.tracing.MicrometerUseCaseTracing;
import br.org.itaipuparquetec.common.infrastructure.trail.tracing.StandaloneUseCaseTracing;
import br.org.itaipuparquetec.common.infrastructure.trail.tracing.UseCaseTracing;
import io.micrometer.tracing.Tracer;
import java.util.Properties;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.BeanDefinitionCustomizer;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.info.BuildProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class AuditTrailAutoConfigurationWiringTest {
   private final ApplicationContextRunner runner = (ApplicationContextRunner)((ApplicationContextRunner)(new ApplicationContextRunner()).withConfiguration(AutoConfigurations.of(new Class[]{AuditTrailAutoConfiguration.class}))).withPropertyValues(new String[]{"audit.enabled=true", "spring.application.name=mirror"});

   AuditTrailAutoConfigurationWiringTest() {
   }

   @Test
   void shouldBindTheDefaultsOfTheTrailSettings() {
      this.runner.run(context -> {
         AuditProperties properties = (AuditProperties)context.getBean(AuditProperties.class);
         Assertions.assertThat(properties.includeReadOnly()).isFalse();
         Assertions.assertThat(properties.cleartext()).isEqualTo(new AuditProperties.Cleartext(true, true, false));
      });
   }

   @Test
   void shouldBindTheTrailSettingsFromTheEnvironment() {
      ((ApplicationContextRunner)this.runner.withPropertyValues(new String[]{"audit.include-read-only=true", "audit.cleartext.confidential=true"})).run(context -> {
         AuditProperties properties = (AuditProperties)context.getBean(AuditProperties.class);
         Assertions.assertThat(properties.includeReadOnly()).isTrue();
         Assertions.assertThat(properties.cleartext().confidential()).isTrue();
      });
   }

   @Test
   void shouldLogTheEventsByDefault() {
      this.runner.run(context -> Assertions.assertThat((AuditEventSink)context.getBean(AuditEventSink.class)).isInstanceOf(Slf4jAuditEventSink.class));
   }

   @Test
   void shouldKeepTheSinkDeclaredByTheService() {
      ((ApplicationContextRunner)this.runner.withBean(AuditEventSink.class, RecordingAuditEventSink::new, new BeanDefinitionCustomizer[0])).run(context -> Assertions.assertThat((AuditEventSink)context.getBean(AuditEventSink.class)).isInstanceOf(RecordingAuditEventSink.class));
   }

   @Test
   void shouldOpenSpansThroughMicrometerTracingWhenATracerIsAvailable() {
      ((ApplicationContextRunner)this.runner.withBean(Tracer.class, () -> Tracer.NOOP, new BeanDefinitionCustomizer[0])).run(context -> Assertions.assertThat((UseCaseTracing)context.getBean(UseCaseTracing.class)).isInstanceOf(MicrometerUseCaseTracing.class));
   }

   @Test
   void shouldGenerateW3cIdentifiersLocallyWhenThereIsNoTracer() {
      this.runner.run(context -> Assertions.assertThat((UseCaseTracing)context.getBean(UseCaseTracing.class)).isInstanceOf(StandaloneUseCaseTracing.class));
   }

   @Test
   void shouldTakeTheSourceFromTheApplicationNameAndTheConfiguredVersion() {
      ((ApplicationContextRunner)this.runner.withPropertyValues(new String[]{"audit.source-version=0.8.0"})).run(context -> Assertions.assertThat((SourceIdentity)context.getBean(SourceIdentity.class)).isEqualTo(new SourceIdentity("mirror", "0.8.0")));
   }

   @Test
   void shouldPreferTheBuildInformationForTheSourceVersion() {
      Properties build = new Properties();
      build.setProperty("version", "1.2.3");
      ((ApplicationContextRunner)((ApplicationContextRunner)this.runner.withPropertyValues(new String[]{"audit.source-version=0.8.0"})).withBean(BuildProperties.class, () -> new BuildProperties(build), new BeanDefinitionCustomizer[0])).run(context -> Assertions.assertThat((SourceIdentity)context.getBean(SourceIdentity.class)).isEqualTo(new SourceIdentity("mirror", "1.2.3")));
   }

   @Test
   void shouldLeaveTheSourceVersionUnknownWhenNothingProvidesIt() {
      this.runner.run(context -> Assertions.assertThat(((SourceIdentity)context.getBean(SourceIdentity.class)).version()).isNull());
   }

   @Test
   void shouldResolveTheTenantInEffectWhenTheServiceRoutesByTenant() {
      RecordingTenantIdentifierService tenants = new RecordingTenantIdentifierService();
      tenants.setTenantId("acme_tenant");
      ((ApplicationContextRunner)this.runner.withBean(TenantIdentifierService.class, () -> tenants, new BeanDefinitionCustomizer[0])).run(context -> Assertions.assertThat(((AuditTenantResolver)context.getBean(AuditTenantResolver.class)).current()).isEqualTo("acme_tenant"));
   }

   @Test
   void shouldResolveTheDefaultTenantWhenTheServiceHasASingleDatabase() {
      this.runner.run(context -> Assertions.assertThat(((AuditTenantResolver)context.getBean(AuditTenantResolver.class)).current()).isEqualTo("hubti"));
   }
}
