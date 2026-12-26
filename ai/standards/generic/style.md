# Code style

How code is written in every language.

<!-- standards-requires: generic/engineering.md -->

**STYLE-001 — Doc comments (MUST).**
- Document every type, constructor, field and function, private and nested ones included, in tests too.
- Document every enum value with one line.
- The first line says what it does, in plain words that do not repeat the name.
- Add one or two lines only when a caller could be surprised: what it reads, writes, downloads, remembers or raises.
- Keep a comment to three lines. A simple function needs only the first.
- A reader can use the thing from its comment without reading the code.
- Do not document generated code.

```text
Poor: Project lookups, cached on disk.
Good: Finds which file of a mod to use. Saves each answer and reuses it, so delete it to see newer releases.
```

**STYLE-002 — Order inside a class (MUST).**
- Fields used by a constructor come before the constructor.
- Group other members by behavior. Do not order them public-first or private-first.
- Do not reorder existing members without a reason.
- A framework requirement overrides this order only through a rule that says so.

**STYLE-003 — One class per file (MUST).**
- A source file holds one class, in tests too.
- An interface and its implementation live in separate files.
- A private helper function may stay with its class.
- Enums may share one file, as the language file says.
- Generated declarations keep their generated place.
- Any other exception is approved by the maintainer and recorded.

**STYLE-004 — Constants and enums have one place (MUST).**
- Declare ordinary named constants and enums in a central `core/constants/` location, not in feature files.
- Structured configuration, such as routes, theme tokens, codecs and registry declarations, stays with its owner.
- A capability owns its constants and enums once it is extracted into a package.
- Do not add a `none` or `unknown` enum value unless the domain or an external contract can produce it.
- Handle an invalid external value explicitly instead of mapping it to a misleading state.

**STYLE-005 — Expected failures are typed results (MUST).**
- A recoverable, expected failure is returned as a typed result, not thrown to the caller of a use case.
- Do not turn a programming defect into a failure result to hide it.
- External exception types do not reach the user interface or the domain.

**STYLE-006 — One failure hierarchy (MUST).**
- Define expected failure types once, in a central domain-safe hierarchy under `core/errors/`.
- Features refer to these types and do not declare parallel ones.
- Keep a few general kinds. Add a kind only when code or a test treats it differently.
- Only the types are central. The responsible layer detects, catches and translates each error.
- The hierarchy does not depend on user interface, transport or persistence code.

**STYLE-007 — Catch by type, never swallow (MUST).**
- Catch known, recoverable exceptions by type, at the layer allowed to translate them.
- Do not turn every unknown error into a generic failure.
- A broad catch at an application boundary may log bounded, non-sensitive context and rethrow with the original stack.
- Handle asynchronous errors.

**STYLE-008 — Empty is not absent (MUST).**
- A collection that was read and has no elements is empty, not null.
- A nullable collection is allowed only when null means something else, such as not loaded, and the contract says so.

**STYLE-009 — One logger (MUST).**
- An application logs through one logger. Do not print to the console in production code.
- Use log levels, and keep messages free of tokens, user identifiers and sensitive payloads.

**STYLE-010 — A file is named after its class (MUST).**
- A file that holds a class is named after it, in the language's casing.
- The folder's own word may be left out: `chapters/mage` holds `MageChapter`.
- A file of functions is named after what they do, not `client`, `utils`, `helpers` or `common`.

