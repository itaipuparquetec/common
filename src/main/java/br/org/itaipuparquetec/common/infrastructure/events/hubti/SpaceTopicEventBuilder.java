package br.org.itaipuparquetec.common.infrastructure.events.hubti;

/**
 * Event of the Spaces about the topic opened, deleted or commented (spaces.topic.created, spaces.topic.deleted,
 * spaces.message.sent): {@code by}, {@code topic}, {@code in} and {@code at} are required.
 */
public final class SpaceTopicEventBuilder extends SpaceItemEventBuilder<SpaceTopicEventBuilder> {

    SpaceTopicEventBuilder(final HubtiEvent.Builder builder, final SpaceEventDefinition spaceEventDefinition) {
        super(builder, spaceEventDefinition, AttributeType.TOPIC, "topic(topicId, topicTitle, topicUrl)");
    }

    /**
     * The topic: its id, its title and the address to open it; the text of the message never goes in the event.
     */
    public SpaceTopicEventBuilder topic(final String topicId, final String topicTitle, final String topicUrl) {
        return item(topicId, topicTitle, topicUrl);
    }

    @Override
    SpaceTopicEventBuilder self() {
        return this;
    }
}
