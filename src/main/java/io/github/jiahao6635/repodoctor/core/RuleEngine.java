package io.github.jiahao6635.repodoctor.core;

import io.github.jiahao6635.repodoctor.rules.GradleWrapperRule;
import io.github.jiahao6635.repodoctor.rules.JdkMinimumVersionRule;
import io.github.jiahao6635.repodoctor.rules.MavenWrapperRule;
import io.github.jiahao6635.repodoctor.security.Redactor;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public final class RuleEngine {
    private final List<Rule> rules;
    private final Redactor redactor;

    public RuleEngine(List<Rule> rules) {
        this(rules, new Redactor());
    }

    public RuleEngine(List<Rule> rules, Redactor redactor) {
        Objects.requireNonNull(rules, "rules");
        this.rules = rules.stream()
                .sorted(Comparator.comparing(Rule::id))
                .toList();
        this.redactor = Objects.requireNonNull(redactor, "redactor");
        validateRuleIds(this.rules);
    }

    public static RuleEngine withBuiltInRules() {
        return new RuleEngine(List.of(
                new JdkMinimumVersionRule(),
                new MavenWrapperRule(),
                new GradleWrapperRule()
        ));
    }

    public ScanResult scan(Path path) throws IOException {
        RepositoryContext repository = RepositoryContext.open(path);
        List<Finding> findings = new ArrayList<>();
        for (Rule rule : rules) {
            try {
                List<Finding> evaluated = Objects.requireNonNull(
                        rule.evaluate(repository),
                        "rule " + rule.id() + " returned null"
                );
                evaluated.stream()
                        .map(redactor::redact)
                        .forEach(findings::add);
            } catch (Exception exception) {
                findings.add(redactor.redact(errorFinding(rule, exception)));
            }
        }
        return redactor.redact(ScanResult.create(repository.root(), findings));
    }

    private Finding errorFinding(Rule rule, Exception exception) {
        String detail = exception.getMessage() == null
                ? exception.getClass().getSimpleName()
                : exception.getClass().getSimpleName() + ": " + exception.getMessage();
        return new Finding(
                rule.id(),
                "Rule execution failed",
                Status.ERROR,
                Severity.HIGH,
                "The check could not be completed safely.",
                List.of(Evidence.of(".", detail)),
                Remediation.of("Review the repository input and report this rule failure if it persists.")
        );
    }

    private void validateRuleIds(List<Rule> rules) {
        Set<String> ids = new HashSet<>();
        for (Rule rule : rules) {
            Objects.requireNonNull(rule, "rules must not contain null");
            String id = Objects.requireNonNull(rule.id(), "rule id");
            if (id.isBlank()) {
                throw new IllegalArgumentException("rule id must not be blank");
            }
            if (!ids.add(id)) {
                throw new IllegalArgumentException("duplicate rule id: " + id);
            }
        }
    }
}
