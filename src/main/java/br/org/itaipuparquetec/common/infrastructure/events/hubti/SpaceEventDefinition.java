package br.org.itaipuparquetec.common.infrastructure.events.hubti;

/**
 * The fixed part of an event of the Spaces (RSF 15.12.1): the object and the action of the type
 * {@code spaces.<object>.<action>}, the badge, the color, the formatter and the sentence of attribute 2.
 */
record SpaceEventDefinition(String object, String action, String badge, String color, String formatter, String sentence) {

    static final String MODULE = "spaces";

    String type() {
        return MODULE + "." + object + "." + action;
    }
}
