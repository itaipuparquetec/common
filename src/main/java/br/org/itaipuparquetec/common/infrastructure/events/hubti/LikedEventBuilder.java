package br.org.itaipuparquetec.common.infrastructure.events.hubti;

import java.time.Instant;

/**
 * Event of the Reactions about an item liked in any module (RSF 18.1.4), of type {@code <module>.<objectType>.reacted}:
 * "Luiza Exemplo curtiu a tarefa Coletas de água". {@code by}, {@code item}, {@code shownAs} and {@code at} are
 * required; {@code in} is optional.
 */
public final class LikedEventBuilder {

    static final String BADGE = "reactions";
    static final String COLOR = "#E4151E";
    static final String FORMATTER = "%s %s %s %s";
    static final String SENTENCE = "curtiu";
    static final String ACTION = "reacted";

    private final HubtiEvent.Builder builder;
    private String authorId;
    private String authorName;
    private String module;
    private String objectType;
    private String objectId;
    private String objectSentence;
    private String objectName;
    private String objectUrl;
    private String contextType;
    private String contextId;
    private String contextName;
    private Instant occurredAt;

    LikedEventBuilder(final HubtiEvent.Builder builder) {
        this.builder = builder;
    }

    /**
     * Who liked: the id of the account in the Groups and its name at the moment of the event.
     */
    public LikedEventBuilder by(final String accountId, final String accountName) {
        this.authorId = accountId;
        this.authorName = accountName;
        return this;
    }

    /**
     * The item liked: the module where it lives (e.g. "spaces"), its type (e.g. "task") and its id.
     */
    public LikedEventBuilder item(final String module, final String objectType, final String objectId) {
        this.module = module;
        this.objectType = objectType;
        this.objectId = objectId;
        return this;
    }

    /**
     * How the item appears in the phrase: the words before the name (e.g. "a tarefa", given by the module because the
     * article depends on the item), the name and the address to open it.
     */
    public LikedEventBuilder shownAs(final String objectSentence, final String objectName, final String objectUrl) {
        this.objectSentence = objectSentence;
        this.objectName = objectName;
        this.objectUrl = objectUrl;
        return this;
    }

    /**
     * Optional context of the item (e.g. the space of the task).
     */
    public LikedEventBuilder in(final String contextType, final String contextId, final String contextName) {
        this.contextType = contextType;
        this.contextId = contextId;
        this.contextName = contextName;
        return this;
    }

    public LikedEventBuilder at(final Instant occurredAt) {
        this.occurredAt = occurredAt;
        return this;
    }

    public HubtiEvent build() {
        requireTheStep("by(accountId, accountName)", authorId);
        requireTheStep("item(module, objectType, objectId)", objectId);
        requireTheStep("shownAs(objectSentence, objectName, objectUrl)", objectSentence);
        requireTheStep("at(occurredAt)", occurredAt);
        builder.author(authorId).type(module, objectType, ACTION).badge(BADGE).color(COLOR).formatter(FORMATTER).occurredAt(occurredAt)
                .attribute(1, AttributeType.ACCOUNT, authorId, authorName, null)
                .attribute(2, AttributeType.SIMPLE_SENTENCE, null, SENTENCE, null)
                .attribute(3, AttributeType.SIMPLE_SENTENCE, null, objectSentence, null)
                .attribute(4, objectType, objectId, objectName, objectUrl);
        if (contextType != null) {
            builder.context(contextType, contextId, contextName);
        }
        return builder.build();
    }

    private void requireTheStep(final String step, final Object value) {
        if (value == null) {
            throw new InvalidHubtiEventException("Invalid event '<module>.<objectType>." + ACTION + "': missing " + step
                    + ", expected it before build()");
        }
    }
}
