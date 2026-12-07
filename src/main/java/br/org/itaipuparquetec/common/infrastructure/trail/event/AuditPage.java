package br.org.itaipuparquetec.common.infrastructure.trail.event;

import br.org.itaipuparquetec.common.infrastructure.trail.annotation.Internal;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

/**
 * A page ({@code Page}) or a slice ({@code Slice}) returned by a use case, as recorded in the audit trail: every item,
 * each one keeping the classification of its own properties, and the position in the whole result.
 *
 * @param content       the items of the page
 * @param totalElements the number of items of the whole result, or {@code null} for a slice, which does not count them
 * @param number        the index of the page, starting at zero
 * @param size          the requested size of the page
 * @param hasNext       whether there is a next page
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record AuditPage(@Internal List<?> content, @Internal Long totalElements, @Internal int number,
                        @Internal int size, @Internal boolean hasNext) {
}
