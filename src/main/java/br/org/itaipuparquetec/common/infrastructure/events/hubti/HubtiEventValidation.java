package br.org.itaipuparquetec.common.infrastructure.events.hubti;

import java.util.List;
import java.util.regex.Pattern;

/**
 * The rules of an event of the Hubti (RF 17.1): the type, the badge, the color, the types of attribute, the sizes and
 * the formatter (RSF 17.1.2). Used by the producers, before writing the event in the outbox, and by the Activities,
 * when assembling it.
 */
public final class HubtiEventValidation {

    public static final int MAX_TYPE = 100;
    public static final int MAX_FORMATTER = 200;
    public static final int MAX_BADGE = 30;
    public static final int MAX_ATTRIBUTE_TYPE = 50;
    public static final int MAX_ID = 100;
    public static final int MAX_LABEL = 500;
    public static final int MAX_URL = 500;
    public static final int MAX_ATTRIBUTES = 20;

    private static final String PLACEHOLDER = "%s";
    private static final Pattern WORD = Pattern.compile("^[a-z][a-z0-9-]*$");
    private static final Pattern TYPE = Pattern.compile("^[a-z][a-z0-9-]*\\.[a-z][a-z0-9-]*\\.[a-z][a-z0-9-]*$");
    private static final Pattern TYPE_PATTERN = Pattern.compile("^([a-z][a-z0-9-]*|\\*)\\.([a-z][a-z0-9-]*|\\*)\\.([a-z][a-z0-9-]*|\\*)$");
    private static final Pattern BADGE = Pattern.compile("^[a-z][a-z0-9_-]*$");
    private static final Pattern COLOR = Pattern.compile("^#[0-9A-Fa-f]{6}$");

    private HubtiEventValidation() {
    }

    public static String requireWord(final String field, final String word) {
        if (word == null || !WORD.matcher(word).matches()) {
            throw invalid(field, word, "a word in lower case, digits or hyphen, like 'spaces'");
        }
        return word;
    }

    public static String requireType(final String type) {
        if (type == null || type.length() > MAX_TYPE || !TYPE.matcher(type).matches()) {
            throw invalid("type", type, "<module>.<object>.<action>, like 'spaces.task.completed', up to " + MAX_TYPE);
        }
        return type;
    }

    public static String requireTypePattern(final String field, final String typePattern) {
        if (typePattern == null || typePattern.length() > MAX_TYPE || !TYPE_PATTERN.matcher(typePattern).matches()) {
            throw invalid(field, typePattern, "<module>.<object>.<action> with * in whole words, like 'spaces.task.*'");
        }
        return typePattern;
    }

    public static String requireBadgeOrNull(final String badge) {
        if (badge != null && (badge.length() > MAX_BADGE || !BADGE.matcher(badge).matches())) {
            throw invalid("badge", badge, "lower case letters, digits, '_' or '-', up to " + MAX_BADGE);
        }
        return badge;
    }

    public static String requireColorOrNull(final String color) {
        if (color != null && !COLOR.matcher(color).matches()) {
            throw invalid("color", color, "#RRGGBB, like '#EF8A17'");
        }
        return color;
    }

    public static String requireAttributeType(final String type) {
        if (type == null || type.length() > MAX_ATTRIBUTE_TYPE || !BADGE.matcher(type).matches()) {
            throw invalid("attribute type", type, "lower case letters, digits, '_' or '-', up to " + MAX_ATTRIBUTE_TYPE);
        }
        return type;
    }

    public static String requireText(final String field, final String text, final int max) {
        if (text == null || text.isBlank() || text.length() > max) {
            throw invalid(field, text, "a text up to " + max + " characters");
        }
        return text;
    }

    public static String requireTextOrNull(final String field, final String text, final int max) {
        if (text != null && text.length() > max) {
            throw invalid(field, text, "a text up to " + max + " characters");
        }
        return text;
    }

    public static void requireAttributeCount(final int count) {
        if (count < 1 || count > MAX_ATTRIBUTES) {
            throw invalid("attributes", String.valueOf(count), "from 1 to " + MAX_ATTRIBUTES + " attributes");
        }
    }

    /**
     * The formatter has one {@code %s} for each ordered attribute, no other {@code %}, and the orders are 1..N.
     */
    public static String requireFormatter(final String formatter, final List<Integer> ordersInAscendingOrder) {
        requireText("formatter", formatter, MAX_FORMATTER);
        final var placeholders = countPlaceholdersIn(formatter);
        final var withoutPlaceholders = formatter.replace(PLACEHOLDER, "");
        if (withoutPlaceholders.contains("%") || placeholders != ordersInAscendingOrder.size()) {
            throw invalid("formatter", formatter, "one %s for each of the " + ordersInAscendingOrder.size() + " ordered attributes");
        }
        requireSequentialOrders(ordersInAscendingOrder);
        return formatter;
    }

    private static void requireSequentialOrders(final List<Integer> ordersInAscendingOrder) {
        for (var position = 1; position <= ordersInAscendingOrder.size(); position++) {
            if (ordersInAscendingOrder.get(position - 1) != position) {
                throw invalid("order", ordersInAscendingOrder.toString(), "the orders 1.." + ordersInAscendingOrder.size() + ", without repetition or gap");
            }
        }
    }

    private static int countPlaceholdersIn(final String formatter) {
        var count = 0;
        var from = formatter.indexOf(PLACEHOLDER);
        while (from >= 0) {
            count++;
            from = formatter.indexOf(PLACEHOLDER, from + PLACEHOLDER.length());
        }
        return count;
    }

    private static InvalidHubtiEventException invalid(final String field, final String value, final String expected) {
        return new InvalidHubtiEventException("Invalid " + field + " '" + value + "': expected " + expected);
    }
}
