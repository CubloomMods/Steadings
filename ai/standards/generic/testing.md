# Testing

What to test and how to name it, in every language.

<!-- standards-requires: generic/engineering.md -->

**TEST-001 — Behavior first (MUST).** Assert observable requirements and meaningful failure cases; do not use implementation snapshots as a substitute.

**TEST-002 — Correct level (MUST).** Unit tests verify pure rules, integration tests verify boundaries, and real runtime tests verify framework-specific behavior. Passing tests at one level do not imply validation of others.

**TEST-003 — Deterministic fixtures (MUST).** Fix seeds, clocks, input order and environment as appropriate. Do not make flaky assertions about probabilistic distributions or live services.

**TEST-004 — Negative paths (MUST).** Test invalid input, authorization failures, missing dependencies, recovery, cancellation and restart where within scope.

**TEST-005 — Verification report (MUST).** Name commands, environment and outcomes. Describe unrun tests and unverified assumptions. Never present simulated observations as measured performance.

**TEST-006 — Performance (MUST).** Performance measurements cover meaningful endpoint or user-visible latency and resource usage, not only isolated helper timings. Compare equivalent workloads and avoid unsupported projections.

**TEST-007 — One subject, mirrored (MUST).**
- Tests mirror the path and responsibility of the code they test, one subject per test file.
- Integration and end-to-end tests live in their own suite, not disguised as unit tests.

**TEST-008 — What deserves a test (MUST).**
- Test application-owned logic, transformations and contracts that can break.
- Plain data types, trivial getters and generated code need no test file of their own.
- Test serialization through its round trip, and a use case through its outcomes.
- Assert a runtime type only when it is part of the contract, such as parsed input or a failure variant.

**TEST-009 — Group and name tests (MUST).**
- Put every test in one group. Groups are one level deep.

| Subject | Group name |
| --- | --- |
| Method | `Method <method>() behaves correctly` |
| Class | `Class <Name> behaves correctly` |

- A test name says the method, the action and the observable result.
- Use exactly `with the correct parameters` when a test checks the arguments that were passed.
- Group and test names are informative on their own, not vague like "works".

**TEST-010 — Setup stays in the test file (MUST).**
- Arrange the doubles and fixtures a file needs in that file.
- Share setup only between tests that all need it, and clean up real resources.
- Do not build shared test infrastructure to save a few lines.
- Do not test the same framework mechanics repeatedly.

**TEST-011 — Fixtures in one place per feature (MUST).**
- Reusable data fixtures live in one test folder per feature and are loaded through one reader.
- Small data may be written inside the test.
- Add a fixture only when a test needs it.

**TEST-012 — Test doubles (MUST).**
- Replace only real collaborators: what reaches outside the unit under test.
- Use real value objects, and do not mock the unit under test.
- Do not add a mocking library or a wrapper only to raise coverage.
- Assert an interaction only when it is part of the behavior.
