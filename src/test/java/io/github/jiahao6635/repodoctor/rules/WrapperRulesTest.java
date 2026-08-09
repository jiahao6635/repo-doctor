package io.github.jiahao6635.repodoctor.rules;

import io.github.jiahao6635.repodoctor.core.Finding;
import io.github.jiahao6635.repodoctor.core.RepositoryContext;
import io.github.jiahao6635.repodoctor.core.Severity;
import io.github.jiahao6635.repodoctor.core.Status;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.util.Locale;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class WrapperRulesTest {
    @TempDir
    Path repository;

    @Test
    void warnsWhenMavenWrapperFilesAreMissing() throws Exception {
        write("pom.xml");

        Finding finding = new MavenWrapperRule()
                .evaluate(RepositoryContext.open(repository))
                .getFirst();

        assertThat(finding.status()).isEqualTo(Status.WARN);
        assertThat(finding.message())
                .contains(".mvn/wrapper/maven-wrapper.properties")
                .contains("mvnw")
                .contains("mvnw.cmd");
        assertThat(finding.remediation().steps()).containsExactly("mvn wrapper:wrapper");
    }

    @Test
    void passesWithACompleteMavenWrapper() throws Exception {
        write("pom.xml");
        write(".mvn/wrapper/maven-wrapper.properties");
        Path script = write("mvnw");
        write("mvnw.cmd");
        makeExecutableWhenRequired(script);

        Finding finding = new MavenWrapperRule()
                .evaluate(RepositoryContext.open(repository))
                .getFirst();

        assertThat(finding.status()).isEqualTo(Status.PASS);
        assertThat(finding.remediation()).isNull();
    }

    @Test
    void failsWhenUnixMavenWrapperIsNotExecutable() throws Exception {
        assumePosixNonWindows();
        write("pom.xml");
        write(".mvn/wrapper/maven-wrapper.properties");
        Path script = write("mvnw");
        write("mvnw.cmd");
        Files.setPosixFilePermissions(
                script,
                Set.of(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE)
        );

        Finding finding = new MavenWrapperRule()
                .evaluate(RepositoryContext.open(repository))
                .getFirst();

        assertThat(finding.status()).isEqualTo(Status.FAIL);
        assertThat(finding.severity()).isEqualTo(Severity.HIGH);
        assertThat(finding.remediation().steps()).containsExactly("chmod +x mvnw");
    }

    @Test
    void passesWithACompleteGradleWrapper() throws Exception {
        write("build.gradle.kts");
        write("gradle/wrapper/gradle-wrapper.jar");
        write("gradle/wrapper/gradle-wrapper.properties");
        Path script = write("gradlew");
        write("gradlew.bat");
        makeExecutableWhenRequired(script);

        Finding finding = new GradleWrapperRule()
                .evaluate(RepositoryContext.open(repository))
                .getFirst();

        assertThat(finding.status()).isEqualTo(Status.PASS);
    }

    @Test
    void skipsAnUnrelatedBuildTool() throws Exception {
        write("package.json");

        Finding maven = new MavenWrapperRule()
                .evaluate(RepositoryContext.open(repository))
                .getFirst();
        Finding gradle = new GradleWrapperRule()
                .evaluate(RepositoryContext.open(repository))
                .getFirst();

        assertThat(maven.status()).isEqualTo(Status.SKIP);
        assertThat(gradle.status()).isEqualTo(Status.SKIP);
    }

    private Path write(String relativePath) throws Exception {
        Path file = repository.resolve(relativePath);
        Files.createDirectories(file.getParent());
        return Files.writeString(file, "");
    }

    private void makeExecutableWhenRequired(Path file) throws Exception {
        if (isWindows()) {
            return;
        }
        try {
            Files.setPosixFilePermissions(
                    file,
                    Set.of(
                            PosixFilePermission.OWNER_READ,
                            PosixFilePermission.OWNER_WRITE,
                            PosixFilePermission.OWNER_EXECUTE
                    )
            );
        } catch (UnsupportedOperationException exception) {
            Assumptions.abort("POSIX permissions are unavailable");
        }
    }

    private void assumePosixNonWindows() throws Exception {
        Assumptions.assumeFalse(isWindows());
        Assumptions.assumeTrue(
                Files.getFileStore(repository).supportsFileAttributeView("posix"),
                "POSIX permissions are required for this test"
        );
    }

    private boolean isWindows() {
        return System.getProperty("os.name", "")
                .toLowerCase(Locale.ROOT)
                .contains("win");
    }
}
