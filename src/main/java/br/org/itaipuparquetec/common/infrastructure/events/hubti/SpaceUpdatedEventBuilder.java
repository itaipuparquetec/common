package br.org.itaipuparquetec.common.infrastructure.events.hubti;

/**
 * Event of the Spaces about the space updated, including the forum and the likes (spaces.space.updated): {@code by},
 * {@code in} and {@code at} are required.
 */
public final class SpaceUpdatedEventBuilder extends SpaceEventBuilder<SpaceUpdatedEventBuilder> {

    SpaceUpdatedEventBuilder(final HubtiEvent.Builder builder, final SpaceEventDefinition spaceEventDefinition) {
        super(builder, spaceEventDefinition);
    }

    @Override
    SpaceUpdatedEventBuilder self() {
        return this;
    }
}
