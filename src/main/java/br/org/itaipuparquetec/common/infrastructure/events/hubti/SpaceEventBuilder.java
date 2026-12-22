package br.org.itaipuparquetec.common.infrastructure.events.hubti;

import java.time.Instant;

/**
 * Base of the builders of the events of the Spaces (RSF 15.12.1): attribute 1 is the account shown in the phrase,
 * attribute 2 the sentence of the action and the space is the context of every event. {@code by}, {@code in} and
 * {@code at} are required; {@code build()} refuses the event without them, with the name of the missing step.
 *
 * @param <B> the builder of the event, returned by each step
 */
public abstract class SpaceEventBuilder<B extends SpaceEventBuilder<B>> {

    private final HubtiEvent.Builder builder;
    private final SpaceEventDefinition spaceEventDefinition;
    private String authorId;
    private String authorName;
    private String spaceId;
    private String spaceName;
    private Instant occurredAt;

    SpaceEventBuilder(final HubtiEvent.Builder builder, final SpaceEventDefinition spaceEventDefinition) {
        this.builder = builder;
        this.spaceEventDefinition = spaceEventDefinition;
    }

    /**
     * Who did the action: the id of the account in the Groups and its name at the moment of the event.
     */
    public B by(final String accountId, final String accountName) {
        this.authorId = accountId;
        this.authorName = accountName;
        return self();
    }

    /**
     * The space where the action happened, the context of the event.
     */
    public B in(final String spaceId, final String spaceName) {
        this.spaceId = spaceId;
        this.spaceName = spaceName;
        return self();
    }

    public B at(final Instant occurredAt) {
        this.occurredAt = occurredAt;
        return self();
    }

    public HubtiEvent build() {
        requireTheStep("by(accountId, accountName)", authorIdOfTheEvent());
        requireTheStep("in(spaceId, spaceName)", spaceId);
        requireTheStep("at(occurredAt)", occurredAt);
        requireTheStepsOfTheEvent();
        builder.author(authorIdOfTheEvent())
                .type(SpaceEventDefinition.MODULE, spaceEventDefinition.object(), spaceEventDefinition.action())
                .badge(spaceEventDefinition.badge()).color(spaceEventDefinition.color())
                .formatter(spaceEventDefinition.formatter()).occurredAt(occurredAt)
                .attribute(1, AttributeType.ACCOUNT, firstAccountId(), firstAccountName(), null)
                .attribute(2, AttributeType.SIMPLE_SENTENCE, null, spaceEventDefinition.sentence(), null);
        addTheAttributesOfTheEventTo(builder);
        return builder.context(AttributeType.SPACE, spaceId, spaceName).build();
    }

    abstract B self();

    void requireTheStepsOfTheEvent() {
    }

    void addTheAttributesOfTheEventTo(final HubtiEvent.Builder builder) {
    }

    String authorIdOfTheEvent() {
        return authorId;
    }

    String firstAccountId() {
        return authorId;
    }

    String firstAccountName() {
        return authorName;
    }

    final void requireTheStep(final String step, final Object value) {
        if (value == null) {
            throw new InvalidHubtiEventException("Invalid event '" + spaceEventDefinition.type() + "': missing " + step
                    + ", expected it before build()");
        }
    }
}
