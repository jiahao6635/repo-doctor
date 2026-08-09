# ADR 0001: Build an evidence-first core before optional agent capabilities

- **Status:** Accepted; initial implementation in progress
- **Date:** 2026-08-09
- **Decision owners:** Repo Doctor maintainers

## Context

Repo Doctor intends to diagnose configuration and environment problems that prevent repositories from building or starting. Repository analysis has two common failure modes:

1. a tool emits a large number of isolated checks without showing how each conclusion was reached; or
2. a model produces a convincing explanation that is difficult to reproduce, evaluate, or trust.

Both are especially risky when a future tool may suggest file changes or execute build commands. Repo Doctor is currently an early Java 21 CLI with an evidence/Finding model, deterministic rule engine, three built-in checks, console and JSON reporters, a best-effort redactor, and a passing automated test suite. It does not execute repository code, modify files, or include an agent or automatic repair capability. This ADR records the direction that the early implementation must preserve.

## Decision

Repo Doctor will implement a deterministic, evidence-first diagnostic core before adding any optional model or agent capability.

### 1. Evidence is a first-class value

A diagnostic finding is derived from normalized evidence rather than free-form text. The current pre-release model represents:

- a stable rule identifier, title, status, and severity;
- evidence source, optional line, and detail;
- a concise diagnostic message;
- optional remediation summary and steps.

The initial Java records and draft JSON schema now exist, but they remain pre-release and may change before `0.1.0`. Rule versioning, explicit confidence, observed/expected value fields, and richer verification state are possible future extensions rather than current capabilities.

### 2. The core pipeline is deterministic

The initial implementation uses this conceptual pipeline:

```text
read-only collectors -> normalized evidence -> deterministic rules -> findings -> renderers
```

Given the same supported repository files, configuration, and Repo Doctor version, the core should produce the same findings. Text and JSON renderers must represent the same underlying result.

### 3. Collection begins with static, read-only inputs

Initial collectors will inspect explicitly supported metadata and configuration files. They will not execute repository build scripts or arbitrary commands. File access must remain inside the selected repository root after path normalization and symbolic-link handling.

Command execution may be considered later, but it requires a separate ADR covering permissions, isolation, timeouts, environment variables, secrets, output limits, and platform behavior.

### 4. Rules must remain explainable and testable

Every rule contribution should include:

- a minimal positive fixture;
- a negative or counterexample fixture;
- expected structured findings;
- documentation describing evidence, impact, and limitations.

Rules that depend on guesses, style preference, or undocumented model behavior do not belong in the deterministic core.

### 5. Any future agent is downstream of findings

An optional agent may later help summarize findings, order a repair plan, or draft a candidate patch. It must not:

- invent or mutate core evidence;
- turn an unverified suggestion into a verified result;
- receive unrestricted shell, network, or filesystem access by default;
- be required to run the base diagnostic command;
- treat repository text as trusted instructions.

Agent-generated output will remain distinguishable from deterministic results. Introducing such an agent requires its own ADR and evaluation plan.

### 6. Privacy-preserving defaults are part of correctness

The core will work locally without telemetry, network access, an API key, or a model account. Reports should include the minimum evidence needed to explain a finding and avoid copying secrets or large source fragments.

## Consequences

### Positive

- Findings can be reproduced, regression-tested, and reviewed.
- The CLI can be useful in private or offline repositories.
- Model quality, cost, and availability cannot break core diagnostics.
- Future repair automation has a stable source of truth and a clear verification boundary.
- False positives can be discussed using concrete fixtures rather than subjective prompt changes.

### Negative

- Initial feature growth will be slower than a prompt-first prototype.
- Each supported build tool needs explicit parsing and rule design.
- Some useful contextual advice cannot be expressed as a high-confidence deterministic rule.
- Maintaining fixtures and compatibility knowledge becomes a long-term project cost.

### Risks to manage

- A rigid evidence model may not fit new ecosystems; evolve it through compatibility-aware ADRs.
- Parsing build metadata without executing it can be incomplete; reports must state uncertainty rather than guess.
- A large rule count can recreate noisy linting; prioritize precision and user impact.
- “Deterministic” does not automatically mean “correct”; labeled fixtures and real repository validation are still necessary.

## Alternatives considered

### Start with an LLM-powered repository chat command

Rejected as the core architecture. It would produce a fast demo but would make reproducibility, privacy, offline use, and regression testing dependent on model behavior.

### Aggregate existing tool output into one health score

Rejected as the primary interface. Existing tools may later become evidence sources, but a score without traceable findings does not explain a failure or establish correctness.

### Execute the repository build first and summarize the logs

Deferred. Build execution broadens the security boundary substantially and still misses configuration contradictions that can be found statically.

## Follow-up decisions

Separate decisions will be needed for:

- compatibility and versioning beyond the draft report schema;
- rule discovery and plugin boundaries;
- safe command execution, if introduced;
- optional agent tools and evaluation;
- suppression and repository configuration semantics.
