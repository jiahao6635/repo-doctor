# Security policy

Repo Doctor is intended to inspect untrusted repositories, so security boundaries are part of the product rather than an optional hardening phase.

## Current support status

There is no published release yet. The repository contains a runnable pre-alpha Java CLI with a small static rule set and a passing automated test suite, but it must not be treated as production-ready software or a security boundary.

Until versioned releases exist, security fixes will be made only on the default development branch. A supported-version table will be added with the first release.

## Reporting a vulnerability

Please do not disclose a vulnerability in a public issue, pull request, discussion, or sample repository.

Use GitHub's private vulnerability reporting page:

<https://github.com/jiahao6635/repo-doctor/security/advisories/new>

If private reporting is unavailable, use a private contact method listed on the maintainer's GitHub profile. If no private channel is available, open a public issue asking for a private security contact **without including vulnerability details**.

Include, when possible:

- the affected commit or version;
- the operating system and Java version;
- a minimal reproduction that contains no real secrets;
- the expected and observed behavior;
- the potential impact;
- any known workaround.

This is currently a small, volunteer-maintained project. Reports will be handled on a best-effort basis; no fixed response or remediation SLA is promised. The maintainer will coordinate disclosure timing with the reporter when practical.

## Threat model for planned implementation

The following are security-sensitive even if a feature is not implemented yet:

- path traversal or symbolic-link escape outside the selected repository root;
- unintended reads of credentials, environment files, SSH material, or unrelated user files;
- command, argument, or environment injection through repository-controlled content;
- execution of malicious Maven, Gradle, Python, shell, or CI configuration;
- denial of service through oversized, recursive, malformed, or adversarial files;
- sensitive content leaking into logs, JSON reports, exceptions, telemetry, or model prompts;
- network access or dependency resolution occurring without explicit user intent;
- unsafe file modification, patch application, or permission changes;
- prompt injection if an optional model or agent layer is introduced;
- a suggestion being represented as verified without deterministic checks.

The current CLI is limited to static, read-only inspection of explicitly supported metadata paths. It normalizes the repository root, rejects escaping relative paths, rejects symbolic links at every inspected path component, limits inspected files to 1 MiB, performs best-effort output redaction, and does not execute remediation commands or repository code. These controls are early and have a limited hostile-input corpus; they are not a sandbox guarantee.

Expanding this boundary requires explicit design review and security regression tests.

## Safe testing

- Use synthetic fixtures instead of real credentials or private repositories.
- Do not test against systems or repositories without authorization.
- Keep proof-of-concept data minimal and non-destructive.
- Do not include secrets in test output, screenshots, or issue attachments.

See [ADR 0001](docs/adr/0001-evidence-first-core.md) for the evidence and agent boundary decision.
