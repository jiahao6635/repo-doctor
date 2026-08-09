package io.github.jiahao6635.repodoctor.rules;

import io.github.jiahao6635.repodoctor.core.Evidence;
import io.github.jiahao6635.repodoctor.core.Finding;
import io.github.jiahao6635.repodoctor.core.Remediation;
import io.github.jiahao6635.repodoctor.core.RepositoryContext;
import io.github.jiahao6635.repodoctor.core.Rule;
import io.github.jiahao6635.repodoctor.core.Severity;
import io.github.jiahao6635.repodoctor.core.Status;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class MavenWrapperRule implements Rule {
    public static final String ID = "build.maven-wrapper";
    private static final List<String> REQUIRED_FILES = List.of(
            ".mvn/wrapper/maven-wrapper.properties",
            "mvnw",
            "mvnw.cmd"
    );

    @Override
    public String id() {
        return ID;
    }

    @Override
    public List<Finding> evaluate(RepositoryContext repository) {
        if (!repository.isRegularFile("pom.xml")) {
            return List.of(new Finding(
                    ID,
                    "Maven Wrapper",
                    Status.SKIP,
                    Severity.INFO,
                    "No pom.xml was found.",
                    List.of(),
                    null
            ));
        }

        List<Evidence> evidence = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        List<String> nonExecutable = new ArrayList<>();
        for (String file : REQUIRED_FILES) {
            if (repository.isRegularFile(file)) {
                if ("mvnw".equals(file) && requiresExecutableBit() && !repository.isExecutable(file)) {
                    nonExecutable.add(file);
                    evidence.add(Evidence.of(file, "Maven Wrapper script is present but not executable."));
                } else {
                    evidence.add(Evidence.of(file, "Required Maven Wrapper file is present."));
                }
            } else {
                missing.add(file);
                evidence.add(Evidence.of(file, "Required Maven Wrapper file is missing."));
            }
        }

        if (!nonExecutable.isEmpty()) {
            return List.of(new Finding(
                    ID,
                    "Maven Wrapper",
                    Status.FAIL,
                    Severity.HIGH,
                    "The Maven Wrapper script is not executable: "
                            + String.join(", ", nonExecutable) + ".",
                    evidence,
                    Remediation.of(
                            "Make the Unix Maven Wrapper script executable and commit the mode change.",
                            "chmod +x mvnw"
                    )
            ));
        }

        if (missing.isEmpty()) {
            return List.of(new Finding(
                    ID,
                    "Maven Wrapper",
                    Status.PASS,
                    Severity.INFO,
                    "The Maven Wrapper is available for Unix-like systems and Windows.",
                    evidence,
                    null
            ));
        }

        return List.of(new Finding(
                ID,
                "Maven Wrapper",
                Status.WARN,
                Severity.MEDIUM,
                "The Maven Wrapper is incomplete; missing: " + String.join(", ", missing) + ".",
                evidence,
                Remediation.of(
                        "Generate and commit a complete Maven Wrapper.",
                        "mvn wrapper:wrapper"
                )
        ));
    }

    private boolean requiresExecutableBit() {
        return !System.getProperty("os.name", "")
                .toLowerCase(Locale.ROOT)
                .contains("win");
    }
}
