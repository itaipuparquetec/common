package br.org.itaipuparquetec.common.infrastructure.events.hubti;

/**
 * Base of the events of the Spaces about one item (topic, folder, file, task or location): the item is attribute 3
 * and, when the event has it, a closing sentence is attribute 4.
 *
 * @param <B> the builder of the event, returned by each step
 */
public abstract class SpaceItemEventBuilder<B extends SpaceItemEventBuilder<B>> extends SpaceEventBuilder<B> {

    private final String attributeType;
    private final String itemStep;
    private String itemId;
    private String itemName;
    private String itemUrl;
    private String closingSentence;

    SpaceItemEventBuilder(final HubtiEvent.Builder builder,
                          final SpaceEventDefinition spaceEventDefinition,
                          final String attributeType,
                          final String itemStep) {
        super(builder, spaceEventDefinition);
        this.attributeType = attributeType;
        this.itemStep = itemStep;
    }

    final B item(final String itemId, final String itemName, final String itemUrl) {
        this.itemId = itemId;
        this.itemName = itemName;
        this.itemUrl = itemUrl;
        return self();
    }

    final B closing(final String closingSentence) {
        this.closingSentence = closingSentence;
        return self();
    }

    @Override
    void requireTheStepsOfTheEvent() {
        requireTheStep(itemStep, itemId);
    }

    @Override
    final void addTheAttributesOfTheEventTo(final HubtiEvent.Builder builder) {
        builder.attribute(3, attributeType, itemId, itemName, itemUrl);
        if (closingSentence != null) {
            builder.attribute(4, AttributeType.SIMPLE_SENTENCE, null, closingSentence, null);
        }
    }
}
