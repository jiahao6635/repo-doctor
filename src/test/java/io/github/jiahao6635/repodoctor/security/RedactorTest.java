package io.github.jiahao6635.repodoctor.security;

import io.github.jiahao6635.repodoctor.core.Evidence;
import io.github.jiahao6635.repodoctor.core.Finding;
import io.github.jiahao6635.repodoctor.core.Remediation;
import io.github.jiahao6635.repodoctor.core.Severity;
import io.github.jiahao6635.repodoctor.core.Status;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RedactorTest {
    private final Redactor redactor = new Redactor();

    @Test
    void redactsCommonCredentialShapes() {
        String input = "Authorization: Bearer abc.def.ghi "
                + "token=plain-secret "
                + "DB_PASSWORD=hunter2 "
                + "CLIENT_SECRET=abc123 "
                + "GITHUB_TOKEN=plainvalue "
                + "\"api_key\": \"json-secret\" "
                + "https://alice:password@example.test "
                + "ghp_123456789012345678901234567890";

        String output = redactor.redact(input);

        assertThat(output)
                .doesNotContain("abc.def.ghi")
                .doesNotContain("plain-secret")
                .doesNotContain("hunter2")
                .doesNotContain("abc123")
                .doesNotContain("plainvalue")
                .doesNotContain("json-secret")
                .doesNotContain("alice:password")
                .doesNotContain("ghp_123456789012345678901234567890")
                .contains(Redactor.REDACTED);
    }

    @Test
    void redactsFindingEvidenceAndRemediation() {
        Finding finding = new Finding(
                "test.secret",
                "Secret check",
                Status.FAIL,
                Severity.HIGH,
                "password=hunter2",
                List.of(Evidence.of("config", "api_key=super-secret")),
                Remediation.of("Remove token=unsafe", "export token=unsafe")
        );

        Finding redacted = redactor.redact(finding);

        assertThat(redacted.message()).doesNotContain("hunter2");
        assertThat(redacted.evidence().getFirst().detail()).doesNotContain("super-secret");
        assertThat(redacted.remediation().summary()).doesNotContain("unsafe");
        assertThat(redacted.remediation().steps().getFirst()).doesNotContain("unsafe");
    }
}
