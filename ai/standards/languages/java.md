# Java

Only what Java does differently.

<!-- standards-requires: generic/style.md, generic/testing.md -->

**JAVA-001 — Types (MUST).**
- Each public top-level type has its own file.
- Enums are nested in one holder, `core/constants/Enums.java`. Enums that other code compiles against are in `api/PublicEnums.java`.
- Use records for immutable values, and copy mutable members defensively.
- Use enums for a fixed set of modes and sealed types for outcomes that differ in shape.

**JAVA-002 — Naming and layout (MUST).**
- PascalCase for types, lowerCamelCase for members, UPPER_SNAKE_CASE for constants, lowercase for packages.
- Interfaces have no `I` prefix.
- Indent with four spaces and import each type explicitly, without wildcards.

**JAVA-003 — Visibility and values (MUST).**
- Use the narrowest visibility that works, and make a field `final` when it is not reassigned.
- Use `Optional` for a return value that may be absent and for a record component. Do not use it for other fields or parameters.
- Doc comments use `/** */`.

**JAVA-004 — JUnit 5 (MUST).**
- Tests use JUnit 5 under `src/test/java`, in a `ClassNameTest` for the class they test.
- A group is a `@Nested` class with a `@DisplayName`.
- Write test doubles by hand until that costs more than a library.

**JAVA-005 — Google Java Format (MUST).**
- Format with `google-java-format` in AOSP mode, run by Spotless.
- Install the [shared commit hook](../generic/commit-checks.md) instead of writing a project one.

**JAVA-006 — Use case shape (MUST).**
- A use case is a class named `<Operation>UseCase` with one public method, `execute()`.
- `execute()` takes one record named `<Operation>Params`.
