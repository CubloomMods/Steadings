# Java

Only what Java does differently.

<!-- standards-requires: generic/style.md, generic/testing.md -->

**JAVA-001 — Types (MUST).**
- Each public top-level type has its own file.
- Enums are nested in one holder, `core/constants/Enums.java`. Enums that other code compiles against are in `api/PublicEnums.java`.
- Use records for immutable values, and copy mutable members defensively.
- Use enums for a fixed set of modes and sealed types for outcomes that differ in shape.
- A sealed type and the types it permits share one folder.
- Named constants are nested classes of one holder, `core/constants/Constants.java`, one for each area. This overrides STYLE-003 for that file.

**JAVA-002 — Naming and layout (MUST).**
- PascalCase for types, lowerCamelCase for members, UPPER_SNAKE_CASE for constants, lowercase for packages.
- Interfaces have no `I` prefix.
- Indent with four spaces and import each type explicitly, without wildcards.

**JAVA-003 — Visibility and values (MUST).**
- Use the narrowest visibility that works, and make a field `final` when it is not reassigned.
- A type or member that another folder of its feature uses is `public`.
- Imports keep the boundary between features (FEAT-005), not package visibility.
- A value that may be missing is an `Optional`: a return value, parameter, field or record component.
- Use `null` only where the platform or a library hands it over or asks for it.
- Doc comments use `/** */`.

**JAVA-004 — JUnit 5 (MUST).**
- Tests use JUnit 5 under `src/test/java`, in a `ClassNameTest` for the class they test.
- A group is a `@Nested` class with a `@DisplayName`.
- Write test doubles by hand until that costs more than a library.

**JAVA-005 — Format and analysis (MUST).**
- Format with `google-java-format` in AOSP mode, run by Spotless.
- Analyze with Error Prone while compiling. An Error Prone error blocks the commit and the build.
- Install the [shared commit hook](../generic/commit-checks.md) instead of writing a project one.

**JAVA-006 — Use case shape (MUST).**
- A use case is a class named `<Operation>UseCase` with one public method, `execute()`.
- `execute()` takes one record named `<Operation>Params`.

**JAVA-007 — The name says the type (MUST).**

A class name ends with its type.

| Type | What it is |
| --- | --- |
| `Entity` | Data of the domain, as a record or a class |
| `Repository` | Reads and saves entities |
| `DataSource` | Reads one external source |
| `Model` | The stored or wire form of an entity |
| `Dto` | Data that only travels between two places |
| `UseCase`, `Params`, `Result` | One operation, its input and its outcome |
| `Service` | Work that needs repositories or other services |
| `Calculator` | Works out a value from its inputs and keeps nothing |
| `Formatter`, `Parser`, `Mapper` | Writes text, reads text, turns one shape into another |
| `State` | What is remembered between calls while the program runs |
| `Gateway` | What the domain asks the platform to do; the implementation ends the same way |
| `Handler` | Reacts to events |
| `Exception`, `Failure` | A thrown error, an expected failure |

- Each file sits in the folder named by the plural of its type, such as `calculators/`.
- `UseCase`, `Params` and `Result` files share `usecases/`.
- A name that already is a type, such as `Queue`, `Cache`, `Clock` or `Throttle`, needs no second one.
- A `Calculator` works from several objects. A decision about one object lives on that object.
- The entry point, `Constants`, `Enums` and test classes keep their own names.
- A class that fits no type is a design question for the owner, not a new suffix.
