# Repo Doctor

**Evidence-first diagnostics for repositories that will not build or start.**

> **Project status: pre-alpha Java CLI.** A small, runnable diagnostic core exists, but the project has only three built-in checks, no published release, no Python checks, no automatic repair, and no AI/agent integration. Expect the interface to evolve before `0.1.0`.

[简体中文](docs/README.zh-CN.md) · [Architecture decision](docs/adr/0001-evidence-first-core.md) · [12-week roadmap](docs/roadmap/12-week-roadmap.md) · [Contributing](CONTRIBUTING.md)

## The problem

A repository can fail long before the compiler prints a useful error. Runtime versions drift between local setup and build metadata, wrappers are incomplete, startup configuration disagrees across files, and several small problems combine into one confusing failure.

Repo Doctor aims to turn those scattered signals into a small set of actionable findings. Every finding should answer:

1. What was observed?
2. Where is the evidence?
3. Why does it matter?
4. What is a bounded next step?

The current implementation is intentionally narrow: it performs deterministic, local checks over a small set of Java build files.

## Quick start

There is no published binary yet, so build the snapshot from source.

Prerequisites:

- JDK 21 or newer
- Git

```bash
git clone https://github.com/jiahao6635/repo-doctor.git
cd repo-doctor

./mvnw test
./mvnw package

java -jar target/repo-doctor-0.1.0-SNAPSHOT.jar --help
java -jar target/repo-doctor-0.1.0-SNAPSHOT.jar check . --format console
java -jar target/repo-doctor-0.1.0-SNAPSHOT.jar check . --format json
```

On Windows, use:

```powershell
mvnw.cmd test
mvnw.cmd package
java -jar target/repo-doctor-0.1.0-SNAPSHOT.jar check . --format console
```

The committed Maven Wrapper downloads the project-pinned Maven version on first use, so a separate Maven installation is not required.

## CLI demo

This is the current console format when checking the current directory. `Target` remains `.`, while the runtime JDK version varies by machine.

```text
$ java -jar target/repo-doctor-0.1.0-SNAPSHOT.jar check . --format console
Repo Doctor 0.1.0-SNAPSHOT
Target: .

[SKIP] build.gradle-wrapper - Gradle Wrapper (INFO)
  No Gradle build file was found.

[PASS] build.maven-wrapper - Maven Wrapper (INFO)
  The Maven Wrapper is available for Unix-like systems and Windows.
  - .mvn/wrapper/maven-wrapper.properties — Required Maven Wrapper file is present.
  - mvnw — Required Maven Wrapper file is present.
  - mvnw.cmd — Required Maven Wrapper file is present.

[PASS] jdk.minimum-version - Minimum JDK version (INFO)
  Current runtime JDK 21 satisfies the repository minimum JDK 21.
  - .java-version:1 — .java-version declares JDK 21
  - pom.xml:24 — maven.compiler.release declares JDK 21
  - runtime — Repo Doctor is running on JDK 21.

Summary: 2 pass, 0 warn, 0 fail, 1 skip, 0 error, 3 total
```

The same result can be emitted as JSON with `--format json`. Its current draft contract is documented in [`schema/report-v1.0.schema.json`](schema/report-v1.0.schema.json).

### Exit codes

| Code | Meaning |
| --- | --- |
| `0` | Checks completed with only `PASS`, `WARN`, or `SKIP` results |
| `1` | At least one check returned `FAIL` or `ERROR` |
| `2` | Invalid input or a top-level scan/runtime error |

Warnings are advisory and do not currently fail the command.

## Evidence-first, not score-first

Repo Doctor does not treat an unexplained “health score” as a diagnosis. The current report model gives each check:

- a stable rule ID, title, status, and severity;
- a human-readable message;
- zero or more evidence entries with source, optional line, and detail;
- optional remediation with a summary and steps.

Text and JSON output are rendered from the same structured result, and findings are sorted deterministically. The project will prefer a small number of high-confidence checks over a large catalogue of speculative advice.

## Why this is not an AI wrapper

The project has no AI or agent dependency today, and the core is designed to remain useful without one:

- scanning works without an API key, model account, or network connection;
- Java collectors and rules own diagnostic facts;
- a future model must not invent evidence or silently change rule results;
- a future agent would receive bounded, typed capabilities rather than unrestricted shell access;
- generated changes would remain proposals until deterministic checks verify them.

Agent-assisted explanation or repair is deliberately outside the first 12-week roadmap. It will require a separate architecture decision and evaluation plan.

## Safety boundary

The current CLI:

- performs static, read-only inspection of explicitly supported metadata paths;
- normalizes the selected repository root and rejects relative paths that escape it;
- rejects symbolic links in every inspected path component;
- refuses to inspect a supported file larger than 1 MiB;
- does not execute repository code or suggested remediation commands;
- does not write to the target repository, call a model, use telemetry, or require network access;
- applies best-effort redaction to common token, password, authorization, and credential patterns in reports.

This is still pre-alpha software with a narrow test corpus. It is not a sandbox or a substitute for a security scanner. Review [SECURITY.md](SECURITY.md) before using it on hostile or sensitive repositories.

## Current support

This table describes code that exists now.

| Capability | Current state |
| --- | --- |
| Implementation | Java 21, Picocli, Jackson |
| CLI | `check [path] --format console\|json` |
| JDK check | Reads `.java-version`, supported Maven compiler declarations, and a limited subset of Gradle toolchain declarations; compares them with the current runtime |
| Maven Wrapper check | Checks for `.mvn/wrapper/maven-wrapper.properties`, `mvnw`, and `mvnw.cmd` when `pom.xml` exists |
| Gradle Wrapper check | Checks the standard wrapper files when `build.gradle` or `build.gradle.kts` exists |
| Output | Deterministic console and JSON reports; draft schema version `1.0` |
| Redaction | Best-effort masking of several common secret formats |
| Automated verification | The Maven test suite currently passes with no failures, errors, or skips |
| Python repository checks | Not implemented |
| CI/runtime drift checks | Not implemented |
| Automatic fixes or command execution | Not implemented |
| AI/agent integration | Not implemented and not required for the core |
| Published release | None |

Static parsing is intentionally incomplete. Dynamic Gradle logic, complex Maven inheritance, arbitrary properties, and unsupported version expressions may be skipped or reported conservatively.

## Architecture

```text
supported repository files
          |
          v
RepositoryContext -> built-in Rule implementations -> Finding list
                                                    |
                                                    v
                                                 Redactor
                                                    |
                                      +-------------+-------------+
                                      |                           |
                               ConsoleReporter               JsonReporter
```

The CLI does not invoke Maven, Gradle, Python, shell scripts, or commands shown in remediation output. See [ADR 0001](docs/adr/0001-evidence-first-core.md) for the architectural rationale.

## Roadmap

The next 12 weeks focus on the Java application startup path rather than broad language coverage:

- stabilize the CLI and report contract;
- deepen fixture-based evaluation and security regression coverage;
- improve JDK, `JAVA_HOME`, and CI runtime diagnostics;
- add narrow Spring configuration, port, and external-service dependency checks;
- explore safe static checks for model and MCP endpoint configuration without adding an agent;
- test on consenting public pilot repositories;
- publish an honest `0.1.0` pre-alpha release before considering Python or agent support.

Automatic patching, autonomous pull requests, hosted dashboards, and agent features remain deferred. See the [detailed 12-week roadmap](docs/roadmap/12-week-roadmap.md).

## Non-goals for `0.1.0`

- replacing compilers, linters, dependency scanners, or security scanners;
- executing arbitrary repository code to “see what happens”;
- producing a universal repository quality score;
- rewriting a repository autonomously;
- requiring an LLM for diagnostics;
- collecting usage telemetry by default.

## Contributing

Early contributions are especially useful when they add a minimal reproducible fixture, identify a false-positive counterexample, improve the evidence model, or narrow an overly broad rule.

Please read [CONTRIBUTING.md](CONTRIBUTING.md), follow the [Code of Conduct](CODE_OF_CONDUCT.md), and report vulnerabilities through the private process in [SECURITY.md](SECURITY.md).

## License

Apache License 2.0. See [LICENSE](LICENSE).
