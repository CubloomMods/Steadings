# Feature-first

How every project is divided, in any language.

<!-- standards-requires: generic/engineering.md -->

**FEAT-001 — Organize by feature (MUST).**
- Group implementation by cohesive business or system capability, then by responsibility.
- A feature owns its data rules, domain contracts and behavior.
- Framework registration and entry points compose features; they do not absorb feature logic.
- Then organize by responsibility inside the feature.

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

**FEAT-004 — Shared independent capabilities (MUST).**
- A reusable capability with its own coherent behavior and no product-specific domain dependencies may be a **shared feature**, not merely a helper.
- In a Flutter app, `shared/features/` can hold self-contained reusable UI/technical capabilities that could become packages.
- Package-readiness is a design property, not an obligation to extract or publish a package.
- A feature-specific capability stays with its owning feature, however many features consume its public contract.

Example: `shared/features/search_filter/` can own a reusable search/filter experience without importing a product's patient or vehicle feature; `features/patient/` still owns patient-specific filtering rules. A generic date picker can be shared from its first use.

**Architecture review questions:** Who owns the business rule? What other capability may call it? Does a shared abstraction have stable semantics? Can it work without the product? Does the proposed dependency create a cycle or duplicated source of truth?

**FEAT-005 — Features meet through contracts (MUST).**
- Cross-capability workflows belong to an explicit application-level orchestrator or another clearly named owner, using typed public contracts.
- A feature does not reach into another feature's implementation internals.
- Collaborate through typed public contracts, events or explicit orchestration.
- Use native event mechanisms when adequate, not an event bus that only hides direct calls.

**FEAT-006 — A feature stands on its own (MUST).**
- A feature is a capability that one sentence describes without naming another feature.
- Code that only serves or extends one feature goes inside that feature.
- Adding a feature directory needs the owner's approval, asked with that sentence.
