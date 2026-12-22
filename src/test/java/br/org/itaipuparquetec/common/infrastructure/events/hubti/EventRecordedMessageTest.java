package br.org.itaipuparquetec.common.infrastructure.events.hubti;

import br.org.itaipuparquetec.common.infrastructure.events.hubti.EventRecordedMessage.EventAttribute;
import br.org.itaipuparquetec.common.infrastructure.events.hubti.EventRecordedMessage.EventHeader;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class EventRecordedMessageTest {

    private static final UUID EVENT_ID = UUID.fromString("01939a5e-7c00-7a1b-9c3d-2f4e5a6b7c8d");

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    @Test
    void mustSerializeTheEventWithoutTheFieldsOfTheOtherKinds() throws Exception {
        final var header = new EventHeader("spaces", "account-1", "spaces.file.uploaded", "files", "#EF8A17", false, "%s %s %s",
                Instant.parse("2026-12-04T10:15:00Z"));

        final var json = objectMapper.writeValueAsString(EventRecordedMessage.ofTheEvent(header, EVENT_ID, "hubti"));

        assertThat(json).contains("\"kind\":\"EVENT\"", "\"type\":\"spaces.file.uploaded\"", "\"hidden\":false")
                .doesNotContain("index", "labelToView", "attributeCount", "theEvent", "anAttribute", "theAck");
    }

    @Test
    void mustReadBackTheAttributeAsItWasWritten() throws Exception {
        final var attribute = EventRecordedMessage.ofTheAttribute(new EventAttribute(3, "file", "file-1", "Planilha.xlsx", "/spaces"), 3, EVENT_ID, "hubti");

        final var read = objectMapper.readValue(objectMapper.writeValueAsString(attribute), EventRecordedMessage.class);

        assertThat(read).isEqualTo(attribute);
        assertThat(read.isAnAttribute()).isTrue();
        assertThat(read.isTheEvent()).isFalse();
        assertThat(read.isTheAck()).isFalse();
    }

    @Test
    void mustTellTheKindOfTheEvent() {
        final var header = new EventHeader("spaces", "account-1", "spaces.file.uploaded", null, null, false, "%s", Instant.EPOCH);

        final var event = EventRecordedMessage.ofTheEvent(header, EVENT_ID, "hubti");

        assertThat(event.isTheEvent()).isTrue();
        assertThat(event.isAnAttribute()).isFalse();
        assertThat(event.isTheAck()).isFalse();
    }

    @Test
    void mustCarryTheAmountOfAttributesInTheAck() {
        final var ack = EventRecordedMessage.ofTheAck(4, EVENT_ID, "hubti");

        assertThat(ack.isTheAck()).isTrue();
        assertThat(ack.attributeCount()).isEqualTo(4);
        assertThat(ack.kind()).isEqualTo(EventRecordedMessage.KIND_ACK);
    }
}
