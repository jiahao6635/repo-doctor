package io.github.jiahao6635.repodoctor.output;

import io.github.jiahao6635.repodoctor.core.Evidence;
import io.github.jiahao6635.repodoctor.core.Finding;
import io.github.jiahao6635.repodoctor.core.Remediation;
import io.github.jiahao6635.repodoctor.core.ScanResult;
import io.github.jiahao6635.repodoctor.security.Redactor;

import java.util.Objects;

public final class ConsoleReporter {
    private final Redactor redactor;

    public ConsoleReporter() {
        this(new Redactor());
    }

    ConsoleReporter(Redactor redactor) {
        this.redactor = Objects.requireNonNull(redactor, "redactor");
    }

    public String render(ScanResult rawResult) {
        ScanResult result = redactor.redact(rawResult);
        StringBuilder output = new StringBuilder();
        output.append("Repo Doctor ").append(result.tool().version()).append('\n');
        output.append("Target: ").append(result.target().path()).append("\n\n");

        for (Finding finding : result.checks()) {
            output.append('[')
                    .append(finding.status())
                    .append("] ")
                    .append(finding.id())
                    .append(" - ")
                    .append(finding.title())
                    .append(" (")
                    .append(finding.severity())
                    .append(")\n");
            output.append("  ").append(finding.message()).append('\n');
            for (Evidence evidence : finding.evidence()) {
                output.append("  - ").append(evidence.source());
                if (evidence.line() != null) {
                    output.append(':').append(evidence.line());
                }
                output.append(" — ").append(evidence.detail()).append('\n');
            }
            Remediation remediation = finding.remediation();
            if (remediation != null) {
                output.append("  Remediation: ").append(remediation.summary()).append('\n');
                for (String step : remediation.steps()) {
                    output.append("    * ").append(step).append('\n');
                }
            }
            output.append('\n');
        }

        ScanResult.Summary summary = result.summary();
        output.append("Summary: ")
                .append(summary.pass()).append(" pass, ")
                .append(summary.warn()).append(" warn, ")
                .append(summary.fail()).append(" fail, ")
                .append(summary.skip()).append(" skip, ")
                .append(summary.error()).append(" error, ")
                .append(summary.total()).append(" total");
        return output.toString();
    }
}
