# Implementation

The steps of a change.

<!-- standards-requires: generic/git.md -->

**IMP-001 — Inspect (MUST).** Read current branch and uncommitted changes, agent instructions, relevant shared/local architecture, source and tests. Verify platform-specific assumptions against actual APIs.

**IMP-002 — Scope (MUST).**
- Establish the task's cohesive functional outcome.
- Divide it into only as many independently useful vertical PR slices as its complexity warrants.
- Each PR has observable behavior, affected boundaries, acceptance tests, risks and exclusions.
- Do not split by directory, layer or arbitrary coding steps.
- Seek owner approval for material changes to approved architecture or product contracts.

**IMP-003 — Implement (MUST).**
- Deliver the smallest complete vertical slice for the current PR: production code, wiring, tests and documentation together.
- A large PR is acceptable when necessary for one coherent outcome.
- Later PRs for the same task keep its project-local task ID and increment their PR sequence.
- Review corrections on an open PR stay on its current branch.

**IMP-004 — Review (MUST).** Inspect the full diff for correctness, duplicated ownership, layering, security, performance, regressions, dead code and accidental scope.

**IMP-005 — Verify (MUST).** Run relevant checks and integration/runtime tests when behavior depends on real frameworks or servers. Record exactly what ran and what did not.

**IMP-006 — Handoff (MUST).**
- Confirm the PR title uses `[<task-ID>-<two-digit-PR-sequence>]`; the task ID has four digits unless the project kept earlier IDs.
- Report task ID, PR sequence, decisions, breaking changes, known limitations, branch/commits, test results and outstanding approval requirements.
- Maintain the task's list of PRs, fixes and associated GitHub issues separately from GitHub's numeric issue IDs.

**IMP-007 — Independent review (MUST).** For complex or risky work, get fresh-eyes review; it complements rather than replaces executed checks.

**IMP-008 — Study before designing (MUST).**
- Before designing behaviour that a user will see, check how the platform and established products behave, and report what you found.
- The study informs behaviour only. Code structure and style follow these standards.

**IMP-009 — A question changes nothing (MUST).**
- A request to analyze, show or plan changes no file, world or running service.
- Change them after the developer says so.
- An approval to run several steps covers those steps only.

**IMP-010 — Show before building (MUST).**
- For a new or redesigned screen, piece of art or building, show a picture or options and wait for the developer's pick.
- A small fix to an approved design needs none.
