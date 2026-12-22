package br.org.itaipuparquetec.common.infrastructure.events.hubti;

/**
 * Event of the Spaces about the file shared or deleted (spaces.file.uploaded, spaces.file.deleted): {@code by}, {@code
 * file}, {@code in} and {@code at} are required.
 */
public final class SpaceFileEventBuilder extends SpaceItemEventBuilder<SpaceFileEventBuilder> {

    SpaceFileEventBuilder(final HubtiEvent.Builder builder, final SpaceEventDefinition spaceEventDefinition) {
        super(builder, spaceEventDefinition, AttributeType.FILE, "file(fileId, fileName, fileUrl)");
    }

    /**
     * The file: its id, its name and the address to open it.
     */
    public SpaceFileEventBuilder file(final String fileId, final String fileName, final String fileUrl) {
        return item(fileId, fileName, fileUrl);
    }

    @Override
    SpaceFileEventBuilder self() {
        return this;
    }
}
