package br.org.itaipuparquetec.common.infrastructure.trail.event;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.SliceImpl;

import java.io.ByteArrayInputStream;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class AuditOutputTest {

    @Test
    void recordsTheOutputAsItIs() {
        final var auditOutput = AuditOutput.of("protocol-9");

        assertThat(auditOutput).isEqualTo(new AuditOutput("protocol-9", null));
    }

    @Test
    void recordsNothingWhenThereIsNoOutput() {
        final var auditOutput = AuditOutput.of(null);

        assertThat(auditOutput).isEqualTo(new AuditOutput(null, null));
    }

    @Test
    void unwrapsTheValueOfAnOptional() {
        assertThat(AuditOutput.of(Optional.of("protocol-9"))).isEqualTo(new AuditOutput("protocol-9", null));
        assertThat(AuditOutput.of(Optional.empty())).isEqualTo(new AuditOutput(null, null));
    }

    @Test
    void recordsEveryItemOfAPageWithItsPosition() {
        final var page = new PageImpl<>(List.of("a", "b"), PageRequest.of(1, 2), 5);

        final var auditOutput = AuditOutput.of(page);

        assertThat(auditOutput).isEqualTo(new AuditOutput(new AuditPage(List.of("a", "b"), 5L, 1, 2, true), null));
    }

    @Test
    void recordsEveryItemOfASliceWithItsPositionButWithoutTheTotal() {
        final var slice = new SliceImpl<>(List.of("a"), PageRequest.of(0, 1), false);

        final var auditOutput = AuditOutput.of(slice);

        assertThat(auditOutput).isEqualTo(new AuditOutput(new AuditPage(List.of("a"), null, 0, 1, false), null));
    }

    @ParameterizedTest
    @MethodSource("outputsReadOnlyOnce")
    void neverReadsAnOutputThatCanBeReadOnlyOnce(final Object output) {
        final var auditOutput = AuditOutput.of(output);

        assertThat(auditOutput).isEqualTo(new AuditOutput(null, OmittedReason.STREAM));
    }

    private static Stream<Object> outputsReadOnlyOnce() {
        return Stream.of(Stream.of("a"), IntStream.of(1), List.of("a").iterator(), new ByteArrayInputStream(new byte[0]));
    }
}
