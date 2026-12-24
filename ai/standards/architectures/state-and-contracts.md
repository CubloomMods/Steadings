# State, lifecycle and contracts

Who owns data and how boundaries behave.

<!-- standards-requires: generic/engineering.md -->

**STATE-001 — Boundary-aware design (MUST).**

Identify concurrency, process, network, authorization and persistence boundaries explicitly. Do not cross a boundary with assumptions about lifetime, identity, retry or atomicity.

Possible layered flow: presentation/transport -> application -> domain; infrastructure implements contracts consumed by application/domain. This is a conceptual map, not mandatory directory names or a fixed number of classes.

**STATE-002 — One source of truth (MUST).** Each mutable fact has an authoritative owner. Derive projections rather than maintaining unsynchronized duplicates; cache with explicit invalidation and expiry semantics where needed.

**STATE-003 — Explicit identity (MUST).** Distinguish durable identities from runtime object handles, session IDs, UI indices and external references. Describe state ownership by instance, user, tenant, world, session or process as appropriate.

**STATE-004 — Lifecycle and failure (MUST).**
- Model the initialization, loading, shutdown, retries, restarts, conversions and partial failures that matter to observable behavior.
- Do not equate an unloaded resource with a deleted one.
- Mark an operation interrupted by an unexpected error as failed; log and rethrow the error.
- A stack profile may narrow when the error is rethrown, in a rule that says so.

**STATE-005 — Determinism (MUST when required).** Make ordering, randomness, timestamps and evaluation inputs explicit. Do not base stable outputs on accidental iteration order or previously observed asynchronous events.

**STATE-006 — Typed boundaries (MUST).** Define meaningful public inputs/outputs, validation and nullability. Validate untrusted data at ingress and authorize resource scope at the server boundary, not from UI visibility.

**STATE-007 — Error ownership (MUST).**
- Handle failures at the boundary that can recover or translate them.
- Do not broadly swallow errors.
- Distinguish expected validation failures from unexpected bugs.
- Log actionable, bounded, non-sensitive context.

**STATE-008 — Integration contracts (MUST).** Document compatibility obligations, versioning, permissions, idempotency/retry semantics and consistency behavior for externally observable operations. Do not promise exactly-once behavior without a proven mechanism.

**STATE-009 — Persistence boundaries (MUST).** Persist what must survive restart, at the correct lifecycle point; keep transactions and concurrent updates explicit. Never infer safe schema/data migration solely from pre-release status.

**STATE-010 — Public extension APIs (MUST).** Expose the smallest stable contract needed by actual callers. Do not add general-purpose plugin registries, dynamic configuration engines or compatibility adapters without demonstrated use.
