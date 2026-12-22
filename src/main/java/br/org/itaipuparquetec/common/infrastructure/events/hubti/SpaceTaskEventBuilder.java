package br.org.itaipuparquetec.common.infrastructure.events.hubti;

/**
 * Event of the Spaces about the task created, updated, deleted, completed or commented (spaces.task.created,
 * spaces.task.updated, spaces.task.deleted, spaces.task.completed, spaces.task.commented): {@code by}, {@code task},
 * {@code in} and {@code at} are required.
 */
public final class SpaceTaskEventBuilder extends SpaceItemEventBuilder<SpaceTaskEventBuilder> {

    SpaceTaskEventBuilder(final HubtiEvent.Builder builder, final SpaceEventDefinition spaceEventDefinition) {
        super(builder, spaceEventDefinition, AttributeType.TASK, "task(taskId, taskName, taskUrl)");
    }

    /**
     * The task: its id, its name and the address to open it; the text of the comment never goes in the event.
     */
    public SpaceTaskEventBuilder task(final String taskId, final String taskName, final String taskUrl) {
        return item(taskId, taskName, taskUrl);
    }

    @Override
    SpaceTaskEventBuilder self() {
        return this;
    }
}
