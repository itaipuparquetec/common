package br.org.itaipuparquetec.common.infrastructure.trail.event;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Slice;

import java.io.InputStream;
import java.util.Iterator;
import java.util.Optional;
import java.util.stream.BaseStream;

/**
 * The output of a use case as recorded in the audit trail. An {@link Optional} is unwrapped and a {@link Page} or a
 * {@link Slice} keeps all its items with the position of the page; a stream is never read, since it can be read only once and the
 * caller still needs it.
 *
 * @param value         what is recorded, or {@code null}
 * @param omittedReason why the output was left out, or {@code null}
 */
public record AuditOutput(Object value, OmittedReason omittedReason) {

    public static AuditOutput of(final Object output) {
        if (output instanceof Optional<?> optional) {
            return of(optional.orElse(null));
        }
        if (output instanceof Page<?> page) {
            return recorded(new AuditPage(page.getContent(), page.getTotalElements(), page.getNumber(), page.getSize(),
                    page.hasNext()));
        }
        if (output instanceof Slice<?> slice) {
            return recorded(new AuditPage(slice.getContent(), null, slice.getNumber(), slice.getSize(), slice.hasNext()));
        }
        if (isReadOnlyOnce(output)) {
            return new AuditOutput(null, OmittedReason.STREAM);
        }
        return recorded(output);
    }

    private static AuditOutput recorded(final Object value) {
        return new AuditOutput(value, null);
    }

    private static boolean isReadOnlyOnce(final Object output) {
        return output instanceof BaseStream<?, ?> || output instanceof Iterator<?> || output instanceof InputStream;
    }
}
