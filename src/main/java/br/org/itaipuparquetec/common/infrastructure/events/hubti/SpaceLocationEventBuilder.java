package br.org.itaipuparquetec.common.infrastructure.events.hubti;

/**
 * Event of the Spaces about the location of the Topos linked to or unlinked from the space (spaces.location.linked,
 * spaces.location.unlinked): {@code by}, {@code location}, {@code in} and {@code at} are required.
 */
public final class SpaceLocationEventBuilder extends SpaceItemEventBuilder<SpaceLocationEventBuilder> {

    SpaceLocationEventBuilder(final HubtiEvent.Builder builder, final SpaceEventDefinition spaceEventDefinition, final String closingSentence) {
        super(builder, spaceEventDefinition, AttributeType.LOCATION, "location(locationId, locationName)");
        closing(closingSentence);
    }

    /**
     * The location: its id and its name with the location above it (e.g. "Foz do Iguaçu, Paraná").
     */
    public SpaceLocationEventBuilder location(final String locationId, final String locationName) {
        return item(locationId, locationName, null);
    }

    @Override
    SpaceLocationEventBuilder self() {
        return this;
    }
}
