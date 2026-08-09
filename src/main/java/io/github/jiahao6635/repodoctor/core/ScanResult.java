package io.github.jiahao6635.repodoctor.core;

import io.github.jiahao6635.repodoctor.BuildInfo;

import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

public record ScanResult(
        String schemaVersion,
        Tool tool,
        Target target,
        Summary summary,
        List<Finding> checks
) {
    public static final String SCHEMA_VERSION = "1.0";
    public static final String TOOL_NAME = "repo-doctor";

    public ScanResult {
        schemaVersion = requireText(schemaVersion, "schemaVersion");
        tool = Objects.requireNonNull(tool, "tool");
        target = Objects.requireNonNull(target, "target");
        checks = Objects.requireNonNull(checks, "checks").stream()
                .sorted(Finding.DETERMINISTIC_ORDER)
                .toList();
        Summary calculated = Summary.from(checks);
        if (summary != null && !summary.equals(calculated)) {
            throw new IllegalArgumentException("summary does not match checks");
        }
        summary = calculated;
    }

    public static ScanResult create(Path target, List<Finding> checks) {
        Objects.requireNonNull(target, "target");
        return new ScanResult(
                SCHEMA_VERSION,
                new Tool(TOOL_NAME, BuildInfo.version()),
                new Target("."),
                null,
                checks
        );
    }

    public boolean hasProblems() {
        return summary.warn() > 0 || summary.fail() > 0 || summary.error() > 0;
    }

    public boolean hasFailures() {
        return summary.fail() > 0 || summary.error() > 0;
    }

    public record Tool(String name, String version) {
        public Tool {
            name = requireText(name, "name");
            version = requireText(version, "version");
        }
    }

    public record Target(String path) {
        public Target {
            path = requireText(path, "path");
        }
    }

    public record Summary(int pass, int warn, int fail, int skip, int error, int total) {
        public Summary {
            if (pass < 0 || warn < 0 || fail < 0 || skip < 0 || error < 0 || total < 0) {
                throw new IllegalArgumentException("summary counts must not be negative");
            }
            if (pass + warn + fail + skip + error != total) {
                throw new IllegalArgumentException("summary total does not match status counts");
            }
        }

        public static Summary from(List<Finding> checks) {
            int pass = 0;
            int warn = 0;
            int fail = 0;
            int skip = 0;
            int error = 0;
            for (Finding finding : checks) {
                switch (finding.status()) {
                    case PASS -> pass++;
                    case WARN -> warn++;
                    case FAIL -> fail++;
                    case SKIP -> skip++;
                    case ERROR -> error++;
                }
            }
            return new Summary(pass, warn, fail, skip, error, checks.size());
        }
    }

    private static String requireText(String value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
        return value;
    }
}
