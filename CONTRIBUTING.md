# Contributing to Repo Doctor

Thank you for helping shape Repo Doctor while it is still small enough for architectural choices to change.

## Start with the current reality

Repo Doctor is a runnable pre-alpha Java 21 CLI. It currently has a deterministic rule engine, console and JSON output, three built-in checks, and a passing automated test suite. The support surface is intentionally narrow; read [ADR 0001](docs/adr/0001-evidence-first-core.md) and the [12-week roadmap](docs/roadmap/12-week-roadmap.md) before proposing broader implementation work.

Early contributions do not need to be large. A minimal failure fixture, a counterexample that would cause a false positive, a documentation correction, or a clearer security boundary can be more valuable than a broad feature.

## Ways to contribute

- Improve the English or Chinese documentation.
- Describe a reproducible Java or Spring build/startup failure.
- Propose a narrow rule with observable evidence and known limitations.
- Review the threat model and identify unsafe assumptions.
- Add positive and negative fixtures to the existing test harness.
- Implement a roadmap item with matching tests and documentation.

For security vulnerabilities, do not open a public issue. Follow [SECURITY.md](SECURITY.md).

## Before starting a large change

Open an issue or discussion before work that changes architecture, adds a dependency, introduces repository command execution, modifies output compatibility, or expands the security boundary. Explain:

- the user problem;
- a minimal reproducible example;
- the evidence Repo Doctor can observe;
- likely false positives and unsupported cases;
- how the result can be tested and verified.

Small documentation fixes do not need advance discussion.

## Development setup

Prerequisites:

- JDK 21
- Git

```bash
git clone https://github.com/jiahao6635/repo-doctor.git
cd repo-doctor
./mvnw test
./mvnw package
java -jar target/repo-doctor-0.1.0-SNAPSHOT.jar check . --format console
```

On Windows, replace `./mvnw` with `mvnw.cmd`. The Wrapper downloads the project-pinned Maven version on first use, so a separate Maven installation is not required. All changes should leave the Wrapper test command passing. If a change cannot be covered automatically, explain the manual verification steps in the pull request.

## Design expectations

### Findings need evidence

A diagnostic rule should not merely state a preference. It should have:

- a stable and narrowly scoped rule ID;
- concrete repository evidence;
- a clear user impact;
- a bounded remediation suggestion;
- a verification method;
- positive and negative examples;
- explicit limitations when static inspection is incomplete.

Prefer one high-confidence rule over several speculative checks.

### Preserve the safety boundary

- Treat all target repository content as untrusted.
- Keep file access inside the selected repository root.
- Do not add network access or telemetry to default scanning.
- Do not log secrets, environment variables, or unnecessary source content.
- Do not execute target repository code without an accepted security design.
- Do not make a model or external service required for core diagnostics.

Any proposal for command execution, file modification, or agent tools requires separate architectural and threat-model review.

### Keep outputs reproducible

Collectors, rules, and renderers should remain separate. For the same supported inputs and Repo Doctor version, results should be stable. Human-readable and machine-readable output should come from the same structured findings.

## Pull request checklist

Before requesting review, confirm that:

- the change has a focused problem statement;
- tests or fixtures cover success, failure, and a counterexample where applicable;
- user-facing behavior and limitations are documented;
- no unrelated formatting or dependency changes are included;
- `./mvnw test` passes, or `mvnw.cmd test` on Windows;
- security implications are called out explicitly;
- the pull request does not claim planned features as implemented.

## Documentation

The root README is English-first. Keep the essential project status, safety boundaries, support matrix, and commands synchronized with [the Chinese introduction](docs/README.zh-CN.md). Architecture decisions belong under `docs/adr/`; time-bounded delivery plans belong under `docs/roadmap/`.

## Community standards

Be constructive, specific, and respectful. By participating, you agree to follow the [Code of Conduct](CODE_OF_CONDUCT.md).
