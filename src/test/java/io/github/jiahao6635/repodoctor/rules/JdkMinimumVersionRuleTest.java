package io.github.jiahao6635.repodoctor.rules;

import io.github.jiahao6635.repodoctor.core.Finding;
import io.github.jiahao6635.repodoctor.core.RepositoryContext;
import io.github.jiahao6635.repodoctor.core.Severity;
import io.github.jiahao6635.repodoctor.core.Status;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class JdkMinimumVersionRuleTest {
    @TempDir
    Path repository;

    @Test
    void passesWhenRuntimeSatisfiesConsistentJavaVersionAndMavenRelease() throws Exception {
        write(".java-version", "21.0.4\n");
        write("pom.xml", """
                <project>
                  <modelVersion>4.0.0</modelVersion>
                  <properties>
                    <maven.compiler.release>21</maven.compiler.release>
                  </properties>
                </project>
                """);

        Finding finding = evaluateWithRuntime(25);

        assertThat(finding.status()).isEqualTo(Status.PASS);
        assertThat(finding.severity()).isEqualTo(Severity.INFO);
        assertThat(finding.message()).contains("runtime JDK 25").contains("minimum JDK 21");
        assertThat(finding.evidence())
                .extracting(evidence -> evidence.source())
                .containsExactly(".java-version", "pom.xml", "runtime");
    }

    @Test
    void failsWhenRuntimeIsBelowTheDeclaredMinimum() throws Exception {
        write("pom.xml", """
                <project>
                  <modelVersion>4.0.0</modelVersion>
                  <properties>
                    <java.version>21</java.version>
                  </properties>
                </project>
                """);

        Finding finding = evaluateWithRuntime(17);

        assertThat(finding.status()).isEqualTo(Status.FAIL);
        assertThat(finding.severity()).isEqualTo(Severity.HIGH);
        assertThat(finding.message()).contains("JDK 17").contains("JDK 21");
        assertThat(finding.remediation().summary()).contains("JDK 21 or newer");
    }

    @Test
    void conflictingDeclarationsFailBeforeRuntimeComparison() throws Exception {
        write(".java-version", "17\n");
        write("build.gradle.kts", """
                java {
                    toolchain {
                        languageVersion.set(JavaLanguageVersion.of(21))
                    }
                }
                """);

        Finding finding = evaluateWithRuntime(25);

        assertThat(finding.status()).isEqualTo(Status.FAIL);
        assertThat(finding.message()).contains("[17, 21]");
        assertThat(finding.evidence())
                .noneMatch(evidence -> evidence.source().equals("runtime"));
    }

    @Test
    void detectsGradleJvmToolchainSubset() throws Exception {
        write("build.gradle.kts", """
                kotlin {
                    jvmToolchain(21)
                }
                """);

        Finding finding = evaluateWithRuntime(21);

        assertThat(finding.status()).isEqualTo(Status.PASS);
        assertThat(finding.evidence())
                .anyMatch(evidence -> evidence.source().equals("build.gradle.kts")
                        && evidence.detail().contains("jvmToolchain"));
    }

    @Test
    void warnsWhenAJavaBuildHasNoSupportedVersionDeclaration() throws Exception {
        write("pom.xml", """
                <project>
                  <modelVersion>4.0.0</modelVersion>
                </project>
                """);

        Finding finding = evaluateWithRuntime(25);

        assertThat(finding.status()).isEqualTo(Status.WARN);
        assertThat(finding.severity()).isEqualTo(Severity.MEDIUM);
        assertThat(finding.message()).contains("No supported minimum JDK");
    }

    @Test
    void skipsRepositoriesWithoutSupportedJavaBuildDescriptors() throws Exception {
        write("README.md", "not a Java repository");

        Finding finding = evaluateWithRuntime(25);

        assertThat(finding.status()).isEqualTo(Status.SKIP);
        assertThat(finding.remediation()).isNull();
    }

    private Finding evaluateWithRuntime(int runtimeFeature) throws Exception {
        JdkMinimumVersionRule rule = new JdkMinimumVersionRule(() -> runtimeFeature);
        return rule.evaluate(RepositoryContext.open(repository)).getFirst();
    }

    private void write(String relativePath, String content) throws Exception {
        Path file = repository.resolve(relativePath);
        Files.createDirectories(file.getParent());
        Files.writeString(file, content);
    }
}
