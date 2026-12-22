package br.org.itaipuparquetec.common.infrastructure.events.hubti;

import br.org.itaipuparquetec.common.infrastructure.trail.event.UuidV7Generator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Random;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class HubtiEventTest {

    private static final Instant OCCURRED_AT = Instant.parse("2026-12-04T10:15:00Z");
    private static final String SPACE_ID = "0b8f0000-0000-4000-8000-000000000003";

    @Test
    void mustBuildTheSequenceOfTheEventWithOneMessagePerAttributeAndTheAck() {
        final var hubtiEvent = anUploadOfFile().build();

        final var messages = hubtiEvent.messages().toList();

        assertThat(messages).hasSize(6);
        assertThat(messages).allSatisfy(message -> {
            assertThat(message.eventId()).isEqualTo(hubtiEvent.eventId());
            assertThat(message.tenant()).isEqualTo("nucleo_socio_ambiental_tenant");
        });
        assertThat(messages.getFirst())
                .extracting(EventRecordedMessage::kind, EventRecordedMessage::source, EventRecordedMessage::authorId,
                        EventRecordedMessage::type, EventRecordedMessage::badge, EventRecordedMessage::color,
                        EventRecordedMessage::hidden, EventRecordedMessage::formatter, EventRecordedMessage::occurredAt)
                .containsExactly("EVENT", "spaces", "account-1", "spaces.file.uploaded", "files", "#EF8A17", false, "%s %s %s 📎", OCCURRED_AT);
        assertThat(messages.subList(1, 5)).extracting(EventRecordedMessage::index).containsExactly(1, 2, 3, 4);
        assertThat(messages.get(4))
                .extracting(EventRecordedMessage::kind, EventRecordedMessage::order, EventRecordedMessage::type, EventRecordedMessage::id)
                .containsExactly("ATTRIBUTE", null, "space", SPACE_ID);
        assertThat(messages.getLast()).extracting(EventRecordedMessage::kind, EventRecordedMessage::attributeCount).containsExactly("ACK", 4);
    }

    @Test
    void mustKeepTheEventHiddenWhenTheProducerAsks() {
        final var hubtiEvent = anUploadOfFile().hidden(true).build();

        assertThat(hubtiEvent.messages().findFirst()).get().extracting(EventRecordedMessage::hidden).isEqualTo(true);
    }

    @Test
    void mustAcceptANewTypeOfAttributeWithoutChangesInTheLibrary() {
        final var hubtiEvent = HubtiEvent.builder(uuidV7Generator(), "topos", "hubti")
                .author("account-1")
                .type("topos", "location", "created")
                .formatter("%s %s %s")
                .attribute(1, AttributeType.ACCOUNT, "account-1", "Ana Exemplo", null)
                .attribute(2, AttributeType.SIMPLE_SENTENCE, null, "cadastrou", null)
                .attribute(3, "geo-area", "area-1", "Toledo", "/topos/#/locations/area-1")
                .occurredAt(OCCURRED_AT)
                .build();

        assertThat(hubtiEvent.messages()).extracting(EventRecordedMessage::type).contains("geo-area");
    }

    @ParameterizedTest
    @MethodSource("invalidEvents")
    void mustRefuseTheEventThatBreaksARule(final UnaryOperator<HubtiEvent.Builder> breaking, final String message) {
        final var builder = breaking.apply(anUploadOfFile());

        assertThatThrownBy(builder::build).isInstanceOf(InvalidHubtiEventException.class).hasMessageContaining(message);
    }

    @Test
    void mustRefuseTheTypeWithAWordOutOfTheShape() {
        final var builder = anUploadOfFile();

        assertThatThrownBy(() -> builder.type("Spaces", "file", "uploaded"))
                .isInstanceOf(InvalidHubtiEventException.class)
                .hasMessageContaining("Invalid module 'Spaces'");
    }

    @Test
    void mustRefuseTheEventWithoutTheMomentOfTheAction() {
        final var builder = anUploadOfFile().occurredAt(null);

        assertThatThrownBy(builder::build).isInstanceOf(NullPointerException.class).hasMessageContaining("occurredAt");
    }

    @Test
    void mustGenerateADifferentIdForEachEvent() {
        final var builder = anUploadOfFile();

        assertThat(builder.build().eventId()).isNotEqualTo(builder.build().eventId());
    }

    static Stream<Arguments> invalidEvents() {
        return Stream.of(
                Arguments.of(op(b -> b.formatter("%s %s")), "Invalid formatter"),
                Arguments.of(op(b -> b.formatter("%s %s %d %s")), "Invalid formatter"),
                Arguments.of(op(b -> b.formatter("%s %s %%s")), "Invalid formatter"),
                Arguments.of(op(b -> b.formatter(null)), "Invalid formatter 'null'"),
                Arguments.of(op(b -> b.attribute(3, AttributeType.FILE, "f2", "Outro.xlsx", null).formatter("%s %s %s %s")), "Invalid order"),
                Arguments.of(op(b -> b.attribute(5, AttributeType.FILE, "f2", "Outro.xlsx", null).formatter("%s %s %s %s")), "Invalid order"),
                Arguments.of(op(b -> b.color("#12345")), "Invalid color"),
                Arguments.of(op(b -> b.badge("Files")), "Invalid badge"),
                Arguments.of(op(b -> b.author(" ")), "Invalid author"),
                Arguments.of(op(b -> b.attribute(4, "Not-Valid", null, "x", null).formatter("%s %s %s %s")), "Invalid attribute type"),
                Arguments.of(op(b -> b.attribute(4, AttributeType.FILE, null, "x".repeat(501), null).formatter("%s %s %s %s")), "Invalid labelToView"),
                Arguments.of(op(b -> b.attribute(4, AttributeType.FILE, "i".repeat(101), "x", null).formatter("%s %s %s %s")), "Invalid id"),
                Arguments.of(op(b -> b.attribute(4, AttributeType.FILE, null, "x", "/" + "u".repeat(500)).formatter("%s %s %s %s")), "Invalid url"),
                Arguments.of(op(HubtiEventTest::withMoreThanTwentyAttributes), "Invalid attributes"));
    }

    private static UnaryOperator<HubtiEvent.Builder> op(final UnaryOperator<HubtiEvent.Builder> operator) {
        return operator;
    }

    private static HubtiEvent.Builder withMoreThanTwentyAttributes(final HubtiEvent.Builder builder) {
        for (var context = 0; context < 18; context++) {
            builder.context(AttributeType.SPACE, "space-" + context, "Espaço");
        }
        return builder;
    }

    private static HubtiEvent.Builder anUploadOfFile() {
        return HubtiEvent.builder(uuidV7Generator(), "spaces", "nucleo_socio_ambiental_tenant")
                .author("account-1")
                .type("spaces", "file", "uploaded")
                .badge("files")
                .color("#EF8A17")
                .formatter("%s %s %s 📎")
                .attribute(1, AttributeType.ACCOUNT, "account-1", "Ana Exemplo", null)
                .attribute(2, AttributeType.SIMPLE_SENTENCE, null, "compartilhou o arquivo", null)
                .attribute(3, AttributeType.FILE, "file-1", "Planilha de coletas.xlsx", "/spaces/#/spaces/" + SPACE_ID + "/files")
                .context(AttributeType.SPACE, SPACE_ID, "Oeste do Paraná")
                .occurredAt(OCCURRED_AT);
    }

    private static UuidV7Generator uuidV7Generator() {
        return new UuidV7Generator(Clock.fixed(OCCURRED_AT, ZoneOffset.UTC), new Random(7));
    }
}
