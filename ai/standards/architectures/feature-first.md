# Feature-first

How every project is divided, in any language.

<!-- standards-requires: generic/engineering.md -->

**FEAT-001 — A feature is a product area (MUST).**
- A feature is one of the main things its users would name when asked what the product does.
- The project lists its features in a `## Features` table in `docs/architecture.md`. Only the owner changes it.
- Everything smaller is a folder inside one of them.
- A base feature is one that others build on. It imports no feature that is not a base feature.
- A feature owns its data rules, domain contracts and behavior.
- Framework registration and entry points compose features; they do not absorb feature logic.

**FEAT-002 — Repository organization (MUST).**
- Name directories for capabilities and responsibilities, not arbitrary package sizes or hypothetical future layers.
- Introduce folders when actual code exists.
- The language profile, not this rule, sets limits on declarations per file.

**FEAT-003 — Shared or feature-owned (MUST).**
- Location follows semantic ownership and feature independence, not a rigid number of consumers.
- Feature-specific business rules stay in their owning feature, even when another feature calls them.
- Reusable, domain-independent technical/UI capabilities may go in shared immediately.
- Avoid speculative abstractions, circular feature imports and duplicated feature ownership.
- A shared capability has no product-specific dependencies and could become a package. Do not extract packages for the sake of it.

**FEAT-004 — Shared code belongs to no product (MUST).**
- Code goes to `shared/` only when it would work unchanged in another project.
- `shared/` and `core/` import no feature.
- A reusable capability with its own behavior may be a shared feature, not merely a helper.
- In a Flutter app, `shared/features/` can hold self-contained reusable UI or technical capabilities.
- Being able to become a package is a design property, not a duty to publish one.

Example: `shared/features/search_filter/` can own a reusable search/filter experience without importing a product's patient or vehicle feature; `features/patient/` still owns patient-specific filtering rules. A generic date picker can be shared from its first use.

**Architecture review questions:** Who owns the business rule? What other capability may call it? Does a shared abstraction have stable semantics? Can it work without the product? Does the proposed dependency create a cycle or duplicated source of truth?

**FEAT-005 — Features meet through contracts (MUST).**
- Cross-capability workflows belong to an explicit application-level orchestrator or another clearly named owner, using typed public contracts.
- A feature does not reach into another feature's implementation internals.
- Collaborate through typed public contracts, events or explicit orchestration.
- Use native event mechanisms when adequate, not an event bus that only hides direct calls.
