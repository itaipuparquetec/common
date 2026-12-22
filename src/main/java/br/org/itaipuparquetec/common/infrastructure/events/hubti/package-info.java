/**
 * Events SDK of the Hubti: how a module tells the Activities (RA 17) that something happened in it, without depending on
 * the Activities being online.
 *
 * <h2>What it is for</h2>
 * When something happens in a module (e.g. a task is completed in the Spaces, an item is liked in the Reactions), the
 * module records an <b>event</b> in the Activities, which turns it into the phrase shown in the timeline
 * ("Ana Exemplo concluiu a tarefa Coletas de água 🎉"), in the counts and in the most active people.
 *
 * <h2>How a producer uses it</h2>
 * <ol>
 *     <li>Turn it on with {@code hubti.events.enabled=true} and create the table {@code outbox} in the schema of the
 *     module, copying {@code hubti-events/outbox.sql} into a migration of the module. Without the table the module does
 *     not start ({@link br.org.itaipuparquetec.common.infrastructure.events.hubti.MissingOutboxTableException}).</li>
 *     <li>Build the event from the catalog: one builder per event, with one method per piece of the phrase, validated in
 *     {@code build()}:
 *     <pre>{@code
 * final var event = hubtiEventPublisher.eventsIn(tenant)
 *         .newTaskCompleted()
 *         .by(accountId, accountName)
 *         .task(taskId, taskName, taskUrl)
 *         .in(spaceId, spaceName)
 *         .at(occurredAt)
 *         .build();
 * hubtiEventPublisher.publish(event);
 *     }</pre></li>
 *     <li>Call {@code publish} inside the transaction of the action: the event is written in the {@code outbox} together
 *     with the data of the action, so either both are saved or neither is.</li>
 * </ol>
 *
 * <h2>What happens next</h2>
 * {@link br.org.itaipuparquetec.common.infrastructure.events.hubti.OutboxRelayJob} reads the {@code outbox} of each
 * tenant every second and {@link br.org.itaipuparquetec.common.infrastructure.events.hubti.OutboxRelay} publishes it in
 * Kafka, in the order it was written, deleting each row after the confirmation of Kafka (delivery at least once). An
 * event travels in the topic {@code hubti.event-recorded} as a sequence with the same key: the {@code EVENT}, one
 * {@code ATTRIBUTE} per attribute and the {@code ACK}. The publisher also writes the deletion of an event
 * ({@code hubti.event-deleted}) and the request to hide or show again the events of a type
 * ({@code hubti.event-visibility-changed}).
 */
package br.org.itaipuparquetec.common.infrastructure.events.hubti;
