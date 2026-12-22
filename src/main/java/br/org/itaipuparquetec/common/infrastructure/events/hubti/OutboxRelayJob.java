package br.org.itaipuparquetec.common.infrastructure.events.hubti;

import br.org.itaipuparquetec.common.application.services.TenantIdentifierService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;

import java.util.Set;
import java.util.function.Supplier;

/**
 * Runs the {@link OutboxRelay} in each tenant, from time to time; the failure of one tenant does not stop the others.
 */
@Slf4j
public class OutboxRelayJob {

    private final OutboxRelay outboxRelay;
    private final Supplier<Set<String>> tenantLister;
    private final TenantIdentifierService tenantIdentifierService;

    public OutboxRelayJob(final OutboxRelay outboxRelay,
                          final Supplier<Set<String>> tenantLister,
                          final TenantIdentifierService tenantIdentifierService) {
        this.outboxRelay = outboxRelay;
        this.tenantLister = tenantLister;
        this.tenantIdentifierService = tenantIdentifierService;
    }

    @Scheduled(fixedDelayString = "${hubti.events.outbox.relay-delay-ms:1000}")
    public void relayInEachTenant() {
        tenantLister.get().forEach(this::relayIn);
    }

    private void relayIn(final String tenant) {
        try {
            tenantIdentifierService.setTenantId(tenant);
            outboxRelay.relayInTheCurrentTenant();
        } catch (final RuntimeException exception) {
            log.atError().addKeyValue("tenant", tenant).setCause(exception).log("The outbox of the tenant was not relayed");
        } finally {
            tenantIdentifierService.clear();
        }
    }
}
