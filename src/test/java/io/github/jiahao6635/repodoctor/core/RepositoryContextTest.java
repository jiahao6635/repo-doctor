package io.github.jiahao6635.repodoctor.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.Assumptions;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RepositoryContextTest {
    @TempDir
    Path repository;

    @Test
    void readsSmallUtf8FilesInsideTheRepository() throws Exception {
        Files.writeString(repository.resolve("pom.xml"), "hello");
        RepositoryContext context = RepositoryContext.open(repository);

        assertThat(context.readUtf8("pom.xml")).contains("hello");
    }

    @Test
    void rejectsPathsThatEscapeTheRepository() throws Exception {
        RepositoryContext context = RepositoryContext.open(repository);

        assertThatThrownBy(() -> context.readUtf8("../secret.txt"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("escapes repository root");
    }

    @Test
    void rejectsIntermediateSymbolicLinksThatEscapeTheRepository() throws Exception {
        Path root = Files.createDirectory(repository.resolve("root"));
        Path outside = Files.createDirectories(repository.resolve("outside/wrapper"));
        Files.writeString(outside.resolve("maven-wrapper.properties"), "secret");
        try {
            Files.createSymbolicLink(root.resolve(".mvn"), repository.resolve("outside"));
        } catch (UnsupportedOperationException | SecurityException exception) {
            Assumptions.abort("Symbolic links are unavailable: " + exception.getMessage());
        } catch (java.io.IOException exception) {
            Assumptions.abort("Symbolic links could not be created: " + exception.getMessage());
        }

        RepositoryContext context = RepositoryContext.open(root);

        assertThatThrownBy(() -> context.readUtf8(".mvn/wrapper/maven-wrapper.properties"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("symbolic links are not inspected");
    }

    @Test
    void rejectsNonDirectoryTargets() throws Exception {
        Path file = Files.writeString(repository.resolve("file.txt"), "content");

        assertThatThrownBy(() -> RepositoryContext.open(file))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("not a directory");
    }
}
