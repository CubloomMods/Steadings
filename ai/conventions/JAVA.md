# Java conventions

Target Java 21. Follow [general conventions](GENERAL.md).

- Use feature-owned classes with cohesive responsibilities and explicit constructor dependencies where appropriate. Avoid service locators and mutable global state; native registration and pure static operations are valid.
- Use records for immutable value contracts, with defensive copies for mutable members. Use enums for finite modes and sealed types for genuinely distinct outcomes. Prefer direct code over unnecessary polymorphism.
- Keep ordinary named application constants and enums in central core/constants ownership (Constants.java and individual enum files under that package, created only when needed). Native registry declarations, cohesive codecs/configuration schemas and type-owned invariants stay with their owners. Avoid magic values and duplicate declarations. Java public top-level types each own their file.
- Use PascalCase types, lowerCamelCase members, UPPER_SNAKE_CASE constants and lowercase packages. Use four-space indentation, explicit imports and consistent formatting. Order fields, constructors, public operations and private helpers coherently.
- Prefer typed collections, narrow visibility and final fields where appropriate. Use Optional for meaningful absence at return boundaries; do not wrap everything in Optional. Avoid broad exception swallowing; handle failures at the owning boundary and log useful context.
- Use Javadoc for public integration contracts and non-obvious invariants. No boilerplate comments, generic base classes or interfaces solely for tests.
