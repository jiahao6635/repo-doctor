package io.github.jiahao6635.repodoctor.core;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Optional;

public final class RepositoryContext {
    private static final long MAX_INSPECTED_FILE_SIZE = 1024L * 1024L;

    private final Path root;

    private RepositoryContext(Path root) {
        this.root = root;
    }

    public static RepositoryContext open(Path path) throws IOException {
        if (path == null) {
            throw new IllegalArgumentException("repository path must not be null");
        }
        Path normalized = path.toAbsolutePath().normalize();
        if (!Files.exists(normalized)) {
            throw new IllegalArgumentException("repository path does not exist: " + normalized);
        }
        if (!Files.isDirectory(normalized)) {
            throw new IllegalArgumentException("repository path is not a directory: " + normalized);
        }
        return new RepositoryContext(normalized.toRealPath());
    }

    public Path root() {
        return root;
    }

    public boolean isRegularFile(String relativePath) {
        Path path = safeResolve(relativePath);
        return Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS);
    }

    public boolean isExecutable(String relativePath) {
        Path path = safeResolve(relativePath);
        return Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS) && Files.isExecutable(path);
    }

    public Optional<String> readUtf8(String relativePath) throws IOException {
        Path path = safeResolve(relativePath);
        if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)) {
            return Optional.empty();
        }
        long size = Files.size(path);
        if (size > MAX_INSPECTED_FILE_SIZE) {
            throw new IOException("refusing to inspect file larger than 1 MiB: " + relativePath);
        }
        return Optional.of(Files.readString(path, StandardCharsets.UTF_8));
    }

    public int lineOf(String content, String fragment) {
        int index = content.indexOf(fragment);
        if (index < 0) {
            return 1;
        }
        int line = 1;
        for (int i = 0; i < index; i++) {
            if (content.charAt(i) == '\n') {
                line++;
            }
        }
        return line;
    }

    private Path safeResolve(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            throw new IllegalArgumentException("relative path must not be blank");
        }
        Path relative = Path.of(relativePath);
        if (relative.isAbsolute()) {
            throw new IllegalArgumentException("path must be repository-relative: " + relativePath);
        }
        Path normalizedRelative = relative.normalize();
        Path candidate = root.resolve(normalizedRelative).normalize();
        if (!candidate.startsWith(root)) {
            throw new IllegalArgumentException("path escapes repository root: " + relativePath);
        }
        Path current = root;
        for (Path component : normalizedRelative) {
            current = current.resolve(component);
            if (Files.isSymbolicLink(current)) {
                throw new IllegalArgumentException(
                        "symbolic links are not inspected: " + relativePath
                );
            }
        }
        return candidate;
    }
}
