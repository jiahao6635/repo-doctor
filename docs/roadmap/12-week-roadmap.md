# Repo Doctor: next 12 weeks

> This is a delivery plan, not a list of existing features. Dates should be assigned when sustained implementation begins.

## Starting point

Repo Doctor is currently a runnable but narrow Java 21 CLI. The repository already contains:

- `check [path] --format console|json`;
- an evidence/Finding model, deterministic rule engine, console reporter, JSON reporter, and draft `1.0` report schema;
- three built-in checks: minimum JDK version, Maven Wrapper completeness, and Gradle Wrapper completeness;
- read-only path handling, a 1 MiB inspected-file limit, best-effort secret redaction, a passing automated test suite, and Java 21 CI;
- no published release, Python rules, CI/runtime drift checks, automatic fixes, command execution, or agent integration.

The roadmap starts from that early skeleton.

## 12-week outcome

Publish an honest `0.1.0` pre-alpha release that helps explain why a supported Java or Spring repository will not build or start, emits evidence-backed findings in console and JSON formats, and runs locally without a model, telemetry, or network access.

The goal is not broad ecosystem coverage. The goal is a trustworthy vertical slice with labeled fixtures, documented limitations, and feedback from real maintainers.

## Scope rules

- Implementation remains Java 21.
- Target repositories remain read-only inputs.
- Static metadata inspection comes before process execution.
- Every enabled rule needs positive and negative fixtures.
- Console and JSON outputs share one structured result model.
- Core diagnostics require no API key, model, hosted service, or telemetry.
- Automatic file modification and autonomous pull requests are out of scope.

## Weekly plan

### Week 1 — Stabilize the existing CLI contract

**Deliverables**

- Review help text, argument validation, exit codes, and error messages.
- Keep the Java report model and `schema/report-v1.0.schema.json` synchronized.
- Add golden coverage for representative console and JSON output.
- Document the compatibility policy for the pre-release schema.

**Exit criteria**

- Exit codes remain `0` for `PASS/WARN/SKIP`, `1` for `FAIL/ERROR`, and `2` for top-level input/runtime errors.
- Schema validation is part of the automated test path.
- A deliberate output contract change cannot land unnoticed.

### Week 2 — Harden repository input boundaries

**Deliverables**

- Expand tests for traversal, symbolic links, malformed paths, unreadable files, oversized files, and Unicode paths.
- Define parser depth, collection, and error-output limits.
- Expand redaction fixtures with common credential shapes and false-positive counterexamples.

**Exit criteria**

- Security fixtures cannot read outside the selected root.
- Supported malformed files fail as bounded rule errors rather than crashing the CLI.
- Reports do not reproduce synthetic secrets used by the regression suite.

### Week 3 — Build a labeled evaluation corpus

**Deliverables**

- Create versioned mini-repositories for valid, invalid, ambiguous, and unsupported cases.
- Track expected findings, false positives, rule errors, and unsupported syntax separately.
- Document how contributors add a fixture and expected result.

**Exit criteria**

- At least 20 focused fixtures exist.
- Each current rule has positive, negative, malformed-input, and counterexample coverage.
- Evaluation runs through one documented command.

### Week 4 — Improve JDK diagnosis precision

**Deliverables**

- Test more Maven compiler property combinations and common parent/property limitations.
- Cover supported Gradle Groovy and Kotlin toolchain declarations without evaluating arbitrary build code.
- Improve evidence locations and conservative handling of unresolved expressions.

**Exit criteria**

- Dynamic or unresolved build logic never becomes a confident guessed version.
- Supported declarations have file-and-line evidence where available.
- Known Maven inheritance and Gradle parsing limitations are documented.

### Week 5 — Add `JAVA_HOME` and CI/runtime drift checks

**Deliverables**

- Compare the current Java runtime with `JAVA_HOME` when it is present, without exposing the full environment value.
- Read a documented subset of GitHub Actions Java setup declarations and common checked-in version files.
- Compare supported workflow and local runtime JDK versions with build metadata.
- Preserve job-level evidence when multiple CI jobs differ.

**Exit criteria**

- Matching, conflicting, missing, and malformed `JAVA_HOME` cases have fixtures that contain no real user paths or secrets.
- Direct workflow values, simple matrices, multiple jobs, missing values, and unsupported expressions have fixtures.
- A mismatch finding contains evidence from both CI and build metadata.
- Unsupported workflow expressions are reported conservatively.

### Week 6 — Add a Spring Boot configuration vertical slice

**Deliverables**

- Detect Spring Boot projects through supported Maven and Gradle declarations.
- Read a narrow subset of `application.properties` and `application.yml`/`yaml` keys related to active profiles, `server.port`, and unresolved placeholders.
- Keep profile merging conservative and avoid interpreting arbitrary Spring expressions or executing the application.

**Exit criteria**

- Fixtures cover properties, YAML, profile-specific files, placeholders with defaults, malformed files, and ambiguous profile selection.
- Findings distinguish a definite startup contradiction from configuration that cannot be resolved statically.
- The support matrix states exactly which Spring keys and merge behaviors are understood.

### Week 7 — Add port and Docker dependency checks

**Deliverables**

- Compare supported Spring `server.port` values with `Dockerfile` `EXPOSE` and simple Compose port mappings.
- Detect a narrow set of declared external services such as database or Redis hosts and compare them with simple Compose service names.
- Treat environment substitutions, generated Compose files, and dynamic networking as unresolved rather than guessed.

**Exit criteria**

- Port mismatch findings cite both Spring and container evidence.
- Missing-service findings require an explicit, statically supported dependency declaration.
- The CLI still executes neither Docker nor the application.

### Week 8 — Add safe model and MCP endpoint configuration checks

**Deliverables**

- Detect an intentionally small set of Spring AI or checked-in endpoint keys for model providers and MCP servers.
- Flag only high-confidence risks such as credentials embedded directly in supported configuration or non-local plaintext endpoints.
- Write a separate security decision for any future opt-in reachability probe, including timeout, redirect, DNS, proxy, secret, and output-redaction behavior.

**Exit criteria**

- Static checks never send a request or interpolate real secrets.
- Localhost development endpoints are distinguished from remote plaintext endpoints.
- No endpoint probe is implemented without an accepted permission and threat-model design.

### Week 9 — Configuration, suppression, and internal rule boundaries

**Deliverables**

- Introduce minimal repository configuration only where fixtures demonstrate the need.
- Add explicit rule selection or suppression with a recorded reason.
- Refine collector, rule, and renderer boundaries so supported files are not reparsed unnecessarily.
- Record a repeatable performance baseline over the fixture corpus.

**Exit criteria**

- Suppression is visible in machine-readable output and cannot silently rewrite evidence.
- Unknown rule IDs and invalid configuration fail clearly.
- Adding a fixture-backed rule does not require changes to the CLI or both reporters.
- Repeated scans over unchanged supported inputs produce byte-stable JSON apart from explicitly documented fields.
- Performance numbers include hardware, repository size, corpus, and command context.

### Week 10 — Public pilot repositories

**Deliverables**

- Test read-only scans on at least three consenting public repositories.
- Review every non-pass result manually with its maintainer when practical.
- Record false positives, confusing wording, missing evidence, and unsupported syntax.

**Exit criteria**

- No pilot result is used in promotion without context and maintainer consent.
- Confirmed false positives become regression fixtures before release.
- The next rule priorities reflect observed pain rather than imagined feature breadth.

### Week 11 — Distribution and release hardening

**Deliverables**

- Verify the shaded JAR on supported CI operating systems and JDK versions.
- Complete install, usage, rule reference, limitations, troubleshooting, and security documentation.
- Define release notes, checksums/signing expectations, and upgrade warnings for the pre-alpha schema.

**Exit criteria**

- A clean checkout can test, package, and invoke the CLI through documented commands.
- Release artifacts are reproducible enough for the documented process and include integrity information.
- Known false positives and unsupported syntax are visible to users.

### Week 12 — Publish `0.1.0` pre-alpha

**Deliverables**

- Publish a versioned artifact and release notes.
- Publish the exact support matrix, fixture evaluation summary, threat-model limitations, and schema policy.
- Open a feedback template that asks for reproducible evidence and a minimal repository case.

**Exit criteria**

- A new user can install the artifact, scan a sample repository, understand a Finding, and reproduce its evidence.
- The release makes no claim of automatic repair, complete ecosystem coverage, or AI capability.
- The following roadmap is based on pilot feedback and observed failures.

## Release gates — targets, not current claims

`0.1.0` is ready only when:

- scanning works without network access, telemetry, an API key, or a model;
- every enabled rule has positive and negative fixtures;
- every non-skip Finding provides concrete evidence or clearly identifies a bounded rule error;
- security regression fixtures cannot escape the selected root;
- at least three pilot repositories have been reviewed with maintainer consent;
- published performance and accuracy numbers include corpus and methodology context;
- support limitations are as prominent as feature claims.

## Explicitly deferred

- LLM explanations or agent planning;
- automatic patch generation or application;
- arbitrary build-command execution;
- GitHub App installation and autonomous pull requests;
- hosted dashboards and repository telemetry;
- universal repository health scoring;
- broad source-level static analysis;
- Python repository diagnostics before the Java/Spring `0.1.0` scope is validated;
- an MCP client, MCP server, or autonomous coding agent.

After `0.1.0`, Python or MCP/agent experiments should proceed only from validated user demand. Any agent experiment requires a new ADR and a deterministic fixture corpus capable of measuring whether it improves outcomes without weakening safety or reproducibility.
