package br.org.itaipuparquetec.common.infrastructure.events.hubti;

import br.org.itaipuparquetec.common.infrastructure.trail.event.UuidV7Generator;

/**
 * The events of the Hubti that a module can record in the Activities, one builder per event, in a tenant. The type,
 * the badge, the color, the formatter and the fixed sentences of each event are fixed here (RSF 15.12.1, RSF 18.1.4);
 * the module informs only the pieces of the phrase. A new event of a module is a new method here.
 */
public final class HubtiEventCatalog {

    private static final String SPACE_BADGE = "space";
    private static final String SPACE_COLOR = "#E91E63";
    private static final String MEMBERS_BADGE = "members";
    private static final String MEMBERS_COLOR = "#7E57C2";
    private static final String TOPOS_BADGE = "topos";
    private static final String TOPOS_COLOR = "#00897B";
    private static final String FORUM_BADGE = "forum";
    private static final String FORUM_COLOR = "#1478BE";
    private static final String FILES_BADGE = "files";
    private static final String FILES_COLOR = "#EF8A17";
    private static final String TASKS_BADGE = "tasks";
    private static final String TASKS_COLOR = "#3B8C2A";
    private static final String ONE_ITEM = "%s %s %s";
    private static final String CREATED = "created";
    private static final String DELETED = "deleted";

    private final String source;
    private final String tenant;
    private final UuidV7Generator uuidV7Generator;

    HubtiEventCatalog(final UuidV7Generator uuidV7Generator, final String source, final String tenant) {
        this.uuidV7Generator = uuidV7Generator;
        this.source = source;
        this.tenant = tenant;
    }

    public LikedEventBuilder newLiked() {
        return new LikedEventBuilder(rawBuilder());
    }

    public SpaceMemberEventBuilder newMemberLinked() {
        return new SpaceMemberEventBuilder(rawBuilder(), member("linked", "chegou ao espaço 👋"));
    }

    public SpaceMemberEventBuilder newMemberUnlinked() {
        return new SpaceMemberEventBuilder(rawBuilder(), member("unlinked", "deixou o espaço"));
    }

    public SpaceLocationEventBuilder newLocationLinked() {
        return new SpaceLocationEventBuilder(rawBuilder(), location("linked", "%s %s %s 📍", "levou o espaço para"), null);
    }

    public SpaceLocationEventBuilder newLocationUnlinked() {
        return new SpaceLocationEventBuilder(rawBuilder(), location("unlinked", "%s %s %s %s", "tirou"), "das localizações do espaço");
    }

    public SpaceUpdatedEventBuilder newSpaceUpdated() {
        final var definition = new SpaceEventDefinition(AttributeType.SPACE, "updated", SPACE_BADGE, SPACE_COLOR, "%s %s", "deu uma renovada no espaço ✨");
        return new SpaceUpdatedEventBuilder(rawBuilder(), definition);
    }

    public SpaceTopicEventBuilder newTopicCreated() {
        return new SpaceTopicEventBuilder(rawBuilder(), forum(AttributeType.TOPIC, CREATED, "%s %s %s 💬", "abriu o tópico"));
    }

    public SpaceTopicEventBuilder newTopicDeleted() {
        return new SpaceTopicEventBuilder(rawBuilder(), forum(AttributeType.TOPIC, DELETED, ONE_ITEM, "excluiu o tópico"));
    }

    public SpaceTopicEventBuilder newMessageSent() {
        return new SpaceTopicEventBuilder(rawBuilder(), forum(AttributeType.MESSAGE, "sent", ONE_ITEM, "comentou no tópico"));
    }

    public SpaceFolderEventBuilder newFolderCreated() {
        return new SpaceFolderEventBuilder(rawBuilder(), files(AttributeType.FOLDER, CREATED, ONE_ITEM, "criou a pasta"));
    }

    public SpaceFolderEventBuilder newFolderDeleted() {
        return new SpaceFolderEventBuilder(rawBuilder(), files(AttributeType.FOLDER, DELETED, ONE_ITEM, "excluiu a pasta"));
    }

    public SpaceFileEventBuilder newFileUploaded() {
        return new SpaceFileEventBuilder(rawBuilder(), files(AttributeType.FILE, "uploaded", "%s %s %s 📎", "compartilhou o arquivo"));
    }

    public SpaceFileEventBuilder newFileDeleted() {
        return new SpaceFileEventBuilder(rawBuilder(), files(AttributeType.FILE, DELETED, ONE_ITEM, "excluiu o arquivo"));
    }

    public SpaceTaskEventBuilder newTaskCreated() {
        return new SpaceTaskEventBuilder(rawBuilder(), task(CREATED, ONE_ITEM, "criou a tarefa"));
    }

    public SpaceTaskEventBuilder newTaskUpdated() {
        return new SpaceTaskEventBuilder(rawBuilder(), task("updated", ONE_ITEM, "alterou a tarefa"));
    }

    public SpaceTaskEventBuilder newTaskDeleted() {
        return new SpaceTaskEventBuilder(rawBuilder(), task(DELETED, ONE_ITEM, "excluiu a tarefa"));
    }

    public SpaceTaskEventBuilder newTaskCompleted() {
        return new SpaceTaskEventBuilder(rawBuilder(), task("completed", "%s %s %s 🎉", "concluiu a tarefa"));
    }

    public SpaceTaskEventBuilder newTaskCommented() {
        return new SpaceTaskEventBuilder(rawBuilder(), task("commented", ONE_ITEM, "comentou na tarefa"));
    }

    public SpaceTaskStatusChangedEventBuilder newTaskStatusChanged() {
        return new SpaceTaskStatusChangedEventBuilder(rawBuilder(), task("status-changed", "%s %s %s %s", "moveu a tarefa"));
    }

    private HubtiEvent.Builder rawBuilder() {
        return HubtiEvent.builder(uuidV7Generator, source, tenant);
    }

    private static SpaceEventDefinition member(final String action, final String sentence) {
        return new SpaceEventDefinition("member", action, MEMBERS_BADGE, MEMBERS_COLOR, "%s %s", sentence);
    }

    private static SpaceEventDefinition location(final String action, final String formatter, final String sentence) {
        return new SpaceEventDefinition(AttributeType.LOCATION, action, TOPOS_BADGE, TOPOS_COLOR, formatter, sentence);
    }

    private static SpaceEventDefinition forum(final String object, final String action, final String formatter, final String sentence) {
        return new SpaceEventDefinition(object, action, FORUM_BADGE, FORUM_COLOR, formatter, sentence);
    }

    private static SpaceEventDefinition files(final String object, final String action, final String formatter, final String sentence) {
        return new SpaceEventDefinition(object, action, FILES_BADGE, FILES_COLOR, formatter, sentence);
    }

    private static SpaceEventDefinition task(final String action, final String formatter, final String sentence) {
        return new SpaceEventDefinition(AttributeType.TASK, action, TASKS_BADGE, TASKS_COLOR, formatter, sentence);
    }
}
