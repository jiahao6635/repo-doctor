package io.github.jiahao6635.repodoctor.core;

import java.util.Comparator;
import java.util.Objects;

public record Evidence(String source, Integer line, String detail) {
    public static final Comparator<Evidence> DETERMINISTIC_ORDER =
            Comparator.comparing(Evidence::source)
                    .thenComparing(Evidence::line, Comparator.nullsLast(Integer::compareTo))
                    .thenComparing(Evidence::detail);

    public Evidence {
        source = requireText(source, "source");
        if (line != null && line < 1) {
            throw new IllegalArgumentException("line must be positive when present");
        }
        detail = requireText(detail, "detail");
    }

    public static Evidence at(String source, int line, String detail) {
        return new Evidence(source, line, detail);
    }

    public static Evidence of(String source, String detail) {
        return new Evidence(source, null, detail);
    }

    private static String requireText(String value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
        return value;
    }
}
