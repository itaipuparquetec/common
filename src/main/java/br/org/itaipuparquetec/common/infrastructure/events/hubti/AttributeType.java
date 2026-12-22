package br.org.itaipuparquetec.common.infrastructure.events.hubti;

/**
 * The most common types of attribute. The list is open: any text in the shape {@code ^[a-z][a-z0-9_-]*$} is accepted.
 */
public final class AttributeType {

    public static final String ACCOUNT = "account";
    public static final String SIMPLE_SENTENCE = "simple_sentence";
    public static final String SPACE = "space";
    public static final String TOPIC = "topic";
    public static final String MESSAGE = "message";
    public static final String FOLDER = "folder";
    public static final String FILE = "file";
    public static final String TASK = "task";
    public static final String GROUP = "group";
    public static final String LOCATION = "location";

    private AttributeType() {
    }
}
