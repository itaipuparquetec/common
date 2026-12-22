package br.org.itaipuparquetec.common.infrastructure.events.hubti;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class HubtiEventValidationTest {

    @ParameterizedTest
    @ValueSource(strings = {"spaces.task.completed", "spaces.task-comment.reacted", "a.b2.c-d"})
    void mustAcceptTheTypeInTheShapeOfModuleObjectAndAction(final String type) {
        assertThat(HubtiEventValidation.requireType(type)).isEqualTo(type);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"spaces.task", "spaces.task.completed.now", "Spaces.task.completed", "spaces.*.completed", "spaces.task_x.completed", "1a.b.c"})
    void mustRefuseTheTypeOutOfTheShape(final String type) {
        assertThatThrownBy(() -> HubtiEventValidation.requireType(type)).isInstanceOf(InvalidHubtiEventException.class).hasMessageContaining("Invalid type");
    }

    @Test
    void mustAcceptTheValuesExactlyAtTheLimits() {
        final var type = "a".repeat(48) + "." + "b".repeat(49) + ".c";
        final var typePattern = "a".repeat(48) + "." + "b".repeat(49) + ".*";

        assertThat(HubtiEventValidation.requireType(type)).hasSize(100);
        assertThat(HubtiEventValidation.requireTypePattern("type", typePattern)).hasSize(100);
        assertThat(HubtiEventValidation.requireBadgeOrNull("b".repeat(30))).hasSize(30);
        assertThat(HubtiEventValidation.requireAttributeType("t".repeat(50))).hasSize(50);
    }

    @Test
    void mustRefuseTheTypeLongerThanTheLimit() {
        final var type = "a".repeat(49) + "." + "b".repeat(49) + ".c";

        assertThatThrownBy(() -> HubtiEventValidation.requireType(type)).isInstanceOf(InvalidHubtiEventException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"spaces.task.*", "*.*.reacted", "*.*.*", "spaces.task.completed"})
    void mustAcceptThePatternWithAsteriskInWholeWords(final String typePattern) {
        assertThat(HubtiEventValidation.requireTypePattern("type", typePattern)).isEqualTo(typePattern);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"spaces.task", "spaces.ta*.completed", "**.task.completed", "spaces.task.completed.x"})
    void mustRefuseThePatternOutOfTheShape(final String typePattern) {
        assertThatThrownBy(() -> HubtiEventValidation.requireTypePattern("excludedType", typePattern))
                .isInstanceOf(InvalidHubtiEventException.class)
                .hasMessageContaining("Invalid excludedType");
    }

    @Test
    void mustRefuseThePatternLongerThanTheLimit() {
        final var typePattern = "a".repeat(49) + "." + "b".repeat(49) + ".*";

        assertThatThrownBy(() -> HubtiEventValidation.requireTypePattern("type", typePattern)).isInstanceOf(InvalidHubtiEventException.class);
    }

    @Test
    void mustAcceptTheOptionalBadgeAndColorWhenAbsent() {
        assertThat(HubtiEventValidation.requireBadgeOrNull(null)).isNull();
        assertThat(HubtiEventValidation.requireColorOrNull(null)).isNull();
    }

    @Test
    void mustAcceptTheBadgeAndTheColorInTheirShapes() {
        assertThat(HubtiEventValidation.requireBadgeOrNull("files_2")).isEqualTo("files_2");
        assertThat(HubtiEventValidation.requireColorOrNull("#ef8a17")).isEqualTo("#ef8a17");
    }

    @Test
    void mustRefuseTheBadgeLongerThanTheLimit() {
        final var badge = "b".repeat(31);

        assertThatThrownBy(() -> HubtiEventValidation.requireBadgeOrNull(badge)).isInstanceOf(InvalidHubtiEventException.class);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"Account", "_account"})
    void mustRefuseTheAttributeTypeOutOfTheShape(final String type) {
        assertThatThrownBy(() -> HubtiEventValidation.requireAttributeType(type)).isInstanceOf(InvalidHubtiEventException.class);
    }

    @Test
    void mustRefuseTheAttributeTypeLongerThanTheLimit() {
        final var type = "t".repeat(51);

        assertThatThrownBy(() -> HubtiEventValidation.requireAttributeType(type)).isInstanceOf(InvalidHubtiEventException.class);
    }

    @Test
    void mustAcceptTheTextsInTheLimits() {
        assertThat(HubtiEventValidation.requireText("labelToView", "x".repeat(500), 500)).hasSize(500);
        assertThat(HubtiEventValidation.requireTextOrNull("url", null, 500)).isNull();
        assertThat(HubtiEventValidation.requireTextOrNull("url", "u".repeat(500), 500)).hasSize(500);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "  "})
    void mustRefuseTheRequiredTextWhenEmpty(final String text) {
        assertThatThrownBy(() -> HubtiEventValidation.requireText("labelToView", text, 500)).isInstanceOf(InvalidHubtiEventException.class);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 21})
    void mustRefuseTheAmountOfAttributesOutOfTheLimits(final int count) {
        assertThatThrownBy(() -> HubtiEventValidation.requireAttributeCount(count))
                .isInstanceOf(InvalidHubtiEventException.class)
                .hasMessageContaining("from 1 to 20");
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 20})
    void mustAcceptTheAmountOfAttributesInTheLimits(final int count) {
        HubtiEventValidation.requireAttributeCount(count);

        assertThat(count).isBetween(1, 20);
    }

    @Test
    void mustAcceptTheFormatterWithOnePlaceholderForEachOrderedAttributeAndLiteralText() {
        assertThat(HubtiEventValidation.requireFormatter("%s %s %s 📍", List.of(1, 2, 3))).isEqualTo("%s %s %s 📍");
    }

    @Test
    void mustRefuseTheFormatterLongerThanTheLimit() {
        final var formatter = "%s" + "x".repeat(199);
        final var orders = List.of(1);

        assertThatThrownBy(() -> HubtiEventValidation.requireFormatter(formatter, orders)).isInstanceOf(InvalidHubtiEventException.class);
    }

    @Test
    void mustRefuseTheOrdersThatDoNotStartAtOne() {
        final var orders = List.of(2, 3);

        assertThatThrownBy(() -> HubtiEventValidation.requireFormatter("%s %s", orders))
                .isInstanceOf(InvalidHubtiEventException.class)
                .hasMessageContaining("Invalid order '[2, 3]'");
    }

    @Test
    void mustRefuseTheRepeatedOrders() {
        final var orders = List.of(1, 1);

        assertThatThrownBy(() -> HubtiEventValidation.requireFormatter("%s %s", orders)).isInstanceOf(InvalidHubtiEventException.class);
    }
}
