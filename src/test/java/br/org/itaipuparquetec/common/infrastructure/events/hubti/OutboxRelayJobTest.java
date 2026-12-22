package br.org.itaipuparquetec.common.infrastructure.events.hubti;

import br.org.itaipuparquetec.common.application.services.TenantIdentifierService;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashSet;
import java.util.List;

import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OutboxRelayJobTest {

    private final OutboxRelay outboxRelay = mock(OutboxRelay.class);
    private final TenantIdentifierService tenantIdentifierService = mock(TenantIdentifierService.class);
    private final OutboxRelayJob outboxRelayJob = new OutboxRelayJob(outboxRelay,
            () -> new LinkedHashSet<>(List.of("hubti", "nucleo_socio_ambiental_tenant")), tenantIdentifierService);

    @Test
    void mustRelayTheOutboxOfEachTenantInsideItsScope() {
        outboxRelayJob.relayInEachTenant();

        final var inOrder = inOrder(tenantIdentifierService, outboxRelay);
        inOrder.verify(tenantIdentifierService).setTenantId("hubti");
        inOrder.verify(outboxRelay).relayInTheCurrentTenant();
        inOrder.verify(tenantIdentifierService).clear();
        inOrder.verify(tenantIdentifierService).setTenantId("nucleo_socio_ambiental_tenant");
        inOrder.verify(outboxRelay).relayInTheCurrentTenant();
        inOrder.verify(tenantIdentifierService).clear();
    }

    @Test
    void mustGoOnWithTheOtherTenantsWhenOneFails() {
        when(outboxRelay.relayInTheCurrentTenant()).thenThrow(new IllegalStateException("database down")).thenReturn(1);

        outboxRelayJob.relayInEachTenant();

        verify(outboxRelay, times(2)).relayInTheCurrentTenant();
        verify(tenantIdentifierService, times(2)).clear();
    }
}
