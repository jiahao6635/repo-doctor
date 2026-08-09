package io.github.jiahao6635.repodoctor.core;

import java.util.List;
import java.util.Objects;

public record Remediation(String summary, List<String> steps) {
    public Remediation {
        summary = Objects.requireNonNull(summary, "summary");
        if (summary.isBlank()) {
            throw new IllegalArgumentException("summary must not be blank");
        }
        steps = List.copyOf(Objects.requireNonNull(steps, "steps"));
        if (steps.stream().anyMatch(step -> step == null || step.isBlank())) {
            throw new IllegalArgumentException("steps must not contain blank values");
        }
    }

    public static Remediation of(String summary, String... steps) {
        return new Remediation(summary, List.of(steps));
    }
}
