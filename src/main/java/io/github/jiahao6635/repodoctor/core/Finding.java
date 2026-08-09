package io.github.jiahao6635.repodoctor.core;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

public record Finding(
        String id,
        String title,
        Status status,
        Severity severity,
        String message,
        List<Evidence> evidence,
        Remediation remediation
) {
    public static final Comparator<Finding> DETERMINISTIC_ORDER =
            Comparator.comparing(Finding::id)
                    .thenComparing(Finding::title)
                    .thenComparing(finding -> finding.status().ordinal())
                    .thenComparing(Finding::message);

    public Finding {
        id = requireText(id, "id");
        title = requireText(title, "title");
        status = Objects.requireNonNull(status, "status");
        severity = Objects.requireNonNull(severity, "severity");
        message = requireText(message, "message");
        evidence = Objects.requireNonNull(evidence, "evidence").stream()
                .sorted(Evidence.DETERMINISTIC_ORDER)
                .toList();
        // A remediation is intentionally optional for passing and skipped checks.
    }

    private static String requireText(String value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
        return value;
    }
}
