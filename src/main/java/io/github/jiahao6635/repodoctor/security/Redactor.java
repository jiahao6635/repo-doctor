package io.github.jiahao6635.repodoctor.security;

import io.github.jiahao6635.repodoctor.core.Evidence;
import io.github.jiahao6635.repodoctor.core.Finding;
import io.github.jiahao6635.repodoctor.core.Remediation;
import io.github.jiahao6635.repodoctor.core.ScanResult;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Redactor {
    public static final String REDACTED = "[REDACTED]";

    private static final Pattern AUTHORIZATION = Pattern.compile(
            "(?i)(authorization\\s*[:=]\\s*(?:bearer|basic)\\s+)([^\\s,;]+)"
    );
    private static final Pattern KEY_VALUE_SECRET = Pattern.compile(
            "(?i)((?:[\"']?)[a-z0-9_.-]*"
                    + "(?:token|password|passwd|secret|api[_-]?key|access[_-]?key)"
                    + "(?:[\"']?)\\s*[:=]\\s*(?:[\"']?))"
                    + "([^\\s\"'&,;]+)([\"']?)"
    );
    private static final Pattern KNOWN_TOKEN = Pattern.compile(
            "\\b(?:gh[pousr]_[A-Za-z0-9]{20,}|github_pat_[A-Za-z0-9_]{20,}|sk-[A-Za-z0-9_-]{20,})\\b"
    );
    private static final Pattern URL_USER_INFO = Pattern.compile(
            "(?i)([a-z][a-z0-9+.-]*://)([^/@\\s:]+):([^/@\\s]+)@"
    );

    public String redact(String value) {
        if (value == null || value.isEmpty()) {
            return value;
        }
        String redacted = URL_USER_INFO.matcher(value).replaceAll("$1" + REDACTED + "@");
        redacted = AUTHORIZATION.matcher(redacted).replaceAll("$1" + REDACTED);
        redacted = replaceKeyValueSecrets(redacted);
        return KNOWN_TOKEN.matcher(redacted).replaceAll(REDACTED);
    }

    public Evidence redact(Evidence evidence) {
        return new Evidence(
                redact(evidence.source()),
                evidence.line(),
                redact(evidence.detail())
        );
    }

    public Remediation redact(Remediation remediation) {
        if (remediation == null) {
            return null;
        }
        List<String> steps = remediation.steps().stream()
                .map(this::redact)
                .toList();
        return new Remediation(redact(remediation.summary()), steps);
    }

    public Finding redact(Finding finding) {
        return new Finding(
                finding.id(),
                redact(finding.title()),
                finding.status(),
                finding.severity(),
                redact(finding.message()),
                finding.evidence().stream().map(this::redact).toList(),
                redact(finding.remediation())
        );
    }

    public ScanResult redact(ScanResult result) {
        return new ScanResult(
                result.schemaVersion(),
                result.tool(),
                new ScanResult.Target(redact(result.target().path())),
                null,
                result.checks().stream().map(this::redact).toList()
        );
    }

    private String replaceKeyValueSecrets(String value) {
        Matcher matcher = KEY_VALUE_SECRET.matcher(value);
        StringBuilder output = new StringBuilder();
        while (matcher.find()) {
            String replacement = matcher.group(1) + REDACTED + matcher.group(3);
            matcher.appendReplacement(output, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(output);
        return output.toString();
    }
}
