package io.github.jiahao6635.repodoctor.output;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.jiahao6635.repodoctor.core.Evidence;
import io.github.jiahao6635.repodoctor.core.Finding;
import io.github.jiahao6635.repodoctor.core.Remediation;
import io.github.jiahao6635.repodoctor.core.ScanResult;
import io.github.jiahao6635.repodoctor.core.Severity;
import io.github.jiahao6635.repodoctor.core.Status;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class JsonReporterTest {
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void rendersTheStableSchemaWithoutMachineSpecificOrNullFields() throws Exception {
        Finding pass = new Finding(
                "a.pass",
                "Passing check",
                Status.PASS,
                Severity.INFO,
                "Everything is ready.",
                List.of(Evidence.of("pom.xml", "A declaration was found.")),
                null
        );
        Finding warning = new Finding(
                "b.warn",
                "Warning check",
                Status.WARN,
                Severity.MEDIUM,
                "A portable wrapper is missing.",
                List.of(Evidence.at("mvnw", 1, "The file is missing.")),
                Remediation.of("Generate the wrapper.", "mvn wrapper:wrapper")
        );
        ScanResult result = ScanResult.create(
                Path.of("/Users/alice/private/repository"),
                List.of(warning, pass)
        );

        String json = new JsonReporter().render(result);
        JsonNode root = objectMapper.readTree(json);

        assertThat(fieldNames(root)).containsExactly(
                "schemaVersion", "tool", "target", "summary", "checks"
        );
        assertThat(root.path("schemaVersion").asText()).isEqualTo("1.0");
        assertThat(root.path("tool").path("name").asText()).isEqualTo("repo-doctor");
        assertThat(root.path("target").path("path").asText()).isEqualTo(".");
        assertThat(json).doesNotContain("/Users/alice").doesNotContain(": null");

        JsonNode summary = root.path("summary");
        assertThat(fieldNames(summary)).containsExactly(
                "pass", "warn", "fail", "skip", "error", "total"
        );
        assertThat(summary.path("pass").asInt()).isOne();
        assertThat(summary.path("warn").asInt()).isOne();
        assertThat(summary.path("total").asInt()).isEqualTo(2);

        JsonNode passingCheck = root.path("checks").get(0);
        assertThat(fieldNames(passingCheck)).containsExactly(
                "id", "title", "status", "severity", "message", "evidence"
        );
        assertThat(passingCheck.path("status").asText()).isEqualTo("pass");
        assertThat(passingCheck.path("severity").asText()).isEqualTo("info");
        assertThat(passingCheck.has("remediation")).isFalse();
        assertThat(passingCheck.path("evidence").get(0).has("line")).isFalse();
        assertThat(passingCheck.path("evidence").get(0).path("detail").asText())
                .isEqualTo("A declaration was found.");

        JsonNode warningCheck = root.path("checks").get(1);
        assertThat(warningCheck.path("status").asText()).isEqualTo("warn");
        assertThat(warningCheck.path("severity").asText()).isEqualTo("medium");
        assertThat(warningCheck.path("remediation").path("summary").asText())
                .isEqualTo("Generate the wrapper.");
        assertThat(warningCheck.path("remediation").path("steps").get(0).asText())
                .isEqualTo("mvn wrapper:wrapper");
    }

    private List<String> fieldNames(JsonNode node) {
        List<String> names = new ArrayList<>();
        node.fieldNames().forEachRemaining(names::add);
        return names;
    }
}
