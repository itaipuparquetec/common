package br.org.itaipuparquetec.common.infrastructure.events.hubti;

/**
 * Event of the Spaces about the folder created or deleted (spaces.folder.created, spaces.folder.deleted): {@code by},
 * {@code folder}, {@code in} and {@code at} are required.
 */
public final class SpaceFolderEventBuilder extends SpaceItemEventBuilder<SpaceFolderEventBuilder> {

    SpaceFolderEventBuilder(final HubtiEvent.Builder builder, final SpaceEventDefinition spaceEventDefinition) {
        super(builder, spaceEventDefinition, AttributeType.FOLDER, "folder(folderId, folderName, folderUrl)");
    }

    /**
     * The folder: its id, its name and the address to open it.
     */
    public SpaceFolderEventBuilder folder(final String folderId, final String folderName, final String folderUrl) {
        return item(folderId, folderName, folderUrl);
    }

    @Override
    SpaceFolderEventBuilder self() {
        return this;
    }
}
