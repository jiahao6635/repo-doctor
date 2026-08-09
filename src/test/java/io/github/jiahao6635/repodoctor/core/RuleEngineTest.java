package io.github.jiahao6635.repodoctor.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RuleEngineTest {
    @TempDir
    Path repository;

    @Test
    void sortsRulesAndFindingsDeterministically() throws Exception {
        Rule zRule = rule("z.rule", "z.finding");
        Rule aRule = rule("a.rule", "a.finding");

        ScanResult first = new RuleEngine(List.of(zRule, aRule)).scan(repository);
        ScanResult second = new RuleEngine(List.of(aRule, zRule)).scan(repository);

        assertThat(first).isEqualTo(second);
        assertThat(first.checks())
                .extracting(Finding::id)
                .containsExactly("a.finding", "z.finding");
        assertThat(first.target().path()).isEqualTo(".");
    }

    @Test
    void convertsRuleExceptionsToRedactedErrorFindings() throws Exception {
        Rule broken = new Rule() {
            @Override
            public String id() {
                return "broken.rule";
            }

            @Override
            public List<Finding> evaluate(RepositoryContext repository) {
                throw new IllegalStateException("Authorization: Bearer top-secret-token");
            }
        };

        ScanResult result = new RuleEngine(List.of(broken)).scan(repository);

        assertThat(result.summary().error()).isOne();
        assertThat(result.hasFailures()).isTrue();
        assertThat(result.checks().getFirst().status()).isEqualTo(Status.ERROR);
        assertThat(result.checks().getFirst().evidence().getFirst().detail())
                .doesNotContain("top-secret-token")
                .contains("[REDACTED]");
    }

    @Test
    void rejectsDuplicateRuleIds() {
        assertThatThrownBy(() -> new RuleEngine(List.of(
                rule("same", "one"),
                rule("same", "two")
        )))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("duplicate rule id");
    }

    private Rule rule(String ruleId, String findingId) {
        return new Rule() {
            @Override
            public String id() {
                return ruleId;
            }

            @Override
            public List<Finding> evaluate(RepositoryContext repository) {
                return List.of(new Finding(
                        findingId,
                        "Test finding",
                        Status.PASS,
                        Severity.INFO,
                        "Deterministic result.",
                        List.of(),
                        null
                ));
            }
        };
    }
}
