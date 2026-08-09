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

public final class GradleWrapperRule implements Rule {
    public static final String ID = "build.gradle-wrapper";
    private static final List<String> REQUIRED_FILES = List.of(
            "gradle/wrapper/gradle-wrapper.jar",
            "gradle/wrapper/gradle-wrapper.properties",
            "gradlew",
            "gradlew.bat"
    );

    @Override
    public String id() {
        return ID;
    }

    @Override
    public List<Finding> evaluate(RepositoryContext repository) {
        boolean isGradleBuild = repository.isRegularFile("build.gradle")
                || repository.isRegularFile("build.gradle.kts");
        if (!isGradleBuild) {
            return List.of(new Finding(
                    ID,
                    "Gradle Wrapper",
                    Status.SKIP,
                    Severity.INFO,
                    "No Gradle build file was found.",
                    List.of(),
                    null
            ));
        }

        List<Evidence> evidence = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        List<String> nonExecutable = new ArrayList<>();
        for (String file : REQUIRED_FILES) {
            if (repository.isRegularFile(file)) {
                if ("gradlew".equals(file) && requiresExecutableBit() && !repository.isExecutable(file)) {
                    nonExecutable.add(file);
                    evidence.add(Evidence.of(file, "Gradle Wrapper script is present but not executable."));
                } else {
                    evidence.add(Evidence.of(file, "Required Gradle Wrapper file is present."));
                }
            } else {
                missing.add(file);
                evidence.add(Evidence.of(file, "Required Gradle Wrapper file is missing."));
            }
        }

        if (!nonExecutable.isEmpty()) {
            return List.of(new Finding(
                    ID,
                    "Gradle Wrapper",
                    Status.FAIL,
                    Severity.HIGH,
                    "The Gradle Wrapper script is not executable: "
                            + String.join(", ", nonExecutable) + ".",
                    evidence,
                    Remediation.of(
                            "Make the Unix Gradle Wrapper script executable and commit the mode change.",
                            "chmod +x gradlew"
                    )
            ));
        }

        if (missing.isEmpty()) {
            return List.of(new Finding(
                    ID,
                    "Gradle Wrapper",
                    Status.PASS,
                    Severity.INFO,
                    "The Gradle Wrapper is available for Unix-like systems and Windows.",
                    evidence,
                    null
            ));
        }

        return List.of(new Finding(
                ID,
                "Gradle Wrapper",
                Status.WARN,
                Severity.MEDIUM,
                "The Gradle Wrapper is incomplete; missing: " + String.join(", ", missing) + ".",
                evidence,
                Remediation.of(
                        "Generate and commit a complete Gradle Wrapper.",
                        "gradle wrapper"
                )
        ));
    }

    private boolean requiresExecutableBit() {
        return !System.getProperty("os.name", "")
                .toLowerCase(Locale.ROOT)
                .contains("win");
    }
}
