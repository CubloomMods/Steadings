# Clean architecture

Domain rules kept apart from the mechanisms around them.

<!-- standards-requires: generic/engineering.md, generic/style.md, architectures/feature-first.md -->

**CLEAN-001 — Domain isolation (MUST where a domain exists).**
- Business rules do not depend on UI widgets, transport handlers, database SDKs or platform entry points.
- Keep external mechanisms behind a meaningful boundary when their behavior requires separation.
- Do not invent a domain layer for a simple adapter with no domain logic.

**CLEAN-002 — Infrastructure ownership (MUST).**
- Persistence, HTTP clients, filesystems, game-engine callbacks, IPC and event registries own their platform access.
- Translate between external formats and internal contracts at the responsible boundary, except where the selected stack profile defines an inherited data model/typed domain entity contract (see Flutter).
- In all cases, persistence/JSON operations are the data layer's responsibility.

**CLEAN-003 — One use case per operation (MUST).**
- Each business operation, in every stack, has one discoverable typed domain/application use-case class, even initially thin CRUD. Predictable use-case boundaries are deliberate.
- Controllers, feature API services and Redux middleware invoke use cases, not data repositories.
- Domain use cases depend on repository interfaces.
- Exempt: pure UI transitions, formatters, and calls to a package, helper or platform API that carry no business operation.
- Follow stricter stack-specific Params and DTO contracts.
- A stack profile may narrow when an operation needs its own use case, in a rule that says so.
- The use case depends on repository interfaces, not on data implementations.
- Do not collect unrelated operations in one use-case class.

**CLEAN-004 — A use case takes one typed input (MUST).**
- A use case receives one typed input object, even for a single value.
- It has no framework, transport or persistence dependencies.
- Reuse an input type only for the same operation, not because the fields match.
- An operation without input uses one shared empty type.
- The language file names the type and the entry method.

**CLEAN-005 — Explicit dependencies (MUST).**
- Compose dependencies at stable entry points and pass them explicitly to domain/application collaborators.
- No service location inside business operations and no hidden mutable globals.
- A global is allowed where the framework gives no way to pass the value in, such as code injected into its classes.
- Native framework registries and pure stateless functions are outside this rule.
- Keep one canonical implementation of each dependency.

**CLEAN-006 — One container, registrations per feature (MUST).**
- When a project uses a dependency container, it has one, composed at the root.
- Each feature registers its own datasources, repositories and use cases. No empty modules.
- Register shared infrastructure at the root, which calls the feature registrations in a controlled order.
- Do not resolve from the container inside business operations.

**CLEAN-007 — Repository, data repository, datasource (MUST).**
- The domain declares the repository interface and the data layer implements it.
- A datasource owns each external source that is actually used. No empty or placeholder datasource.
- The repository coordinates sources, converts models to entities and translates failures.
- Only the repository calls a datasource.

**CLEAN-008 — Datasource throws, repository translates (MUST).**
- A datasource returns the source's model, or throws a typed external exception.
- It does not return domain failures or translate errors into domain terms.
- The repository receives the mapper through its constructor. Catching by type is preferred.
- One shared, injected mapper translates recognized exceptions into the failure hierarchy.
- An unexpected error stays an exception.

**CLEAN-009 — Entities first, DTOs when needed (MUST).**
- Use the `Entity` + extending serializable `Model` boundary for ordinary domain data.
- Add a separate DTO contract or DTO model only when a transfer/operation payload differs in semantics or shape from the entity and model.
- Do not generate parallel DTO classes as boilerplate.
- Data-only request/response representations may stay in the data layer.
- Domain-visible DTO contracts are domain-safe and have explicit mapping at the appropriate boundary.
- This does not bypass domain `Params` types (CLEAN-004) or generated serialization for JSON-backed data models.

```text
UserModel extends UserEntity              # Default domain-data mapping.
CreateUserRequestDtoModel                 # Only if the create payload has
                                          # a genuinely distinct contract.
```

- Domain logic and presentation use entities, which need no serialization. Data models extend them and own serialization.
- Datasources return models. Repositories and use cases return entities.
- An action that only changes the interface needs no invented data layers or use case.
