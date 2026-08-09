package io.github.jiahao6635.repodoctor;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import picocli.CommandLine;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class RepoDoctorCliTest {
    @TempDir
    Path repository;

    @Test
    void runsCheckWithJsonOutputAndProducesDeterministicResults() throws Exception {
        Files.writeString(repository.resolve(".java-version"), "21\n");

        Execution first = execute("check", repository.toString(), "--format", "json");
        Execution second = execute("check", repository.toString(), "--format", "json");

        assertThat(first.exitCode()).isZero();
        assertThat(first.error()).isEmpty();
        assertThat(first.output()).isEqualTo(second.output());

        JsonNode json = new ObjectMapper().readTree(first.output());
        assertThat(json.path("target").path("path").asText()).isEqualTo(".");
        assertThat(json.path("summary").path("pass").asInt()).isOne();
        assertThat(json.path("summary").path("skip").asInt()).isEqualTo(2);
    }

    @Test
    void warningsDoNotFailTheCommand() throws Exception {
        Files.writeString(repository.resolve("pom.xml"), """
                <project>
                  <modelVersion>4.0.0</modelVersion>
                </project>
                """);

        Execution execution = execute("check", repository.toString(), "--format", "console");

        assertThat(execution.exitCode()).isZero();
        assertThat(execution.output()).contains("[WARN]").contains("Summary:");
    }

    @Test
    void failuresReturnExitCodeOne() throws Exception {
        Files.writeString(repository.resolve(".java-version"), "999\n");

        Execution execution = execute("check", repository.toString(), "--format", "json");

        assertThat(execution.exitCode()).isOne();
        assertThat(execution.output()).contains("\"status\" : \"fail\"");
    }

    @Test
    void invalidPathsReturnExitCodeTwo() {
        Execution execution = execute(
                "check",
                repository.resolve("does-not-exist").toString(),
                "--format",
                "json"
        );

        assertThat(execution.exitCode()).isEqualTo(2);
        assertThat(execution.error()).contains("repository path does not exist");
    }

    @Test
    void rejectsUnsupportedFormatsAsUsageErrors() {
        Execution execution = execute(
                "check",
                repository.toString(),
                "--format",
                "xml"
        );

        assertThat(execution.exitCode()).isEqualTo(CommandLine.ExitCode.USAGE);
        assertThat(execution.error()).contains("expected one of: console, json");
    }

    @Test
    void reportsTheBuildVersionFromTheFilteredResource() {
        Execution execution = execute("--version");

        assertThat(execution.exitCode()).isZero();
        assertThat(execution.output()).contains("repo-doctor 0.1.0-SNAPSHOT");
    }

    private Execution execute(String... args) {
        StringWriter output = new StringWriter();
        StringWriter error = new StringWriter();
        CommandLine commandLine = RepoDoctor.commandLine();
        commandLine.setOut(new PrintWriter(output, true));
        commandLine.setErr(new PrintWriter(error, true));
        int exitCode = commandLine.execute(args);
        return new Execution(exitCode, output.toString(), error.toString());
    }

    private record Execution(int exitCode, String output, String error) {
    }
}
