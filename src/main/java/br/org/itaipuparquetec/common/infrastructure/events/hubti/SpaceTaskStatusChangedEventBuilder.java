package br.org.itaipuparquetec.common.infrastructure.events.hubti;

/**
 * Event of the Spaces about the task moved to another status (spaces.task.status-changed): {@code by}, {@code task},
 * {@code to}, {@code in} and {@code at} are required.
 */
public final class SpaceTaskStatusChangedEventBuilder extends SpaceItemEventBuilder<SpaceTaskStatusChangedEventBuilder> {

    private String statusSentence;

    SpaceTaskStatusChangedEventBuilder(final HubtiEvent.Builder builder, final SpaceEventDefinition spaceEventDefinition) {
        super(builder, spaceEventDefinition, AttributeType.TASK, "task(taskId, taskName, taskUrl)");
    }

    /**
     * The task: its id, its name and the address to open it.
     */
    public SpaceTaskStatusChangedEventBuilder task(final String taskId, final String taskName, final String taskUrl) {
        return item(taskId, taskName, taskUrl);
    }

    /**
     * The new status, as the end of the phrase (e.g. "para Em andamento").
     */
    public SpaceTaskStatusChangedEventBuilder to(final String statusSentence) {
        this.statusSentence = statusSentence;
        return closing(statusSentence);
    }

    @Override
    SpaceTaskStatusChangedEventBuilder self() {
        return this;
    }

    @Override
    void requireTheStepsOfTheEvent() {
        super.requireTheStepsOfTheEvent();
        requireTheStep("to(statusSentence)", statusSentence);
    }
}
