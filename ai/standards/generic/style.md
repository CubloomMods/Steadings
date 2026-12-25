# Code style

How code is written in every language.

<!-- standards-requires: generic/engineering.md -->

**STYLE-001 — Doc comments (MUST).**
- Document every declaration that is not private: types, constructors, fields and methods.
- Document every enum value with one line.
- Document a private method when it holds a decision or a rule.
- Say what it is for and what can go wrong, without repeating the name. Do not skip a member because it looks obvious.
- Include invariants, units, errors, side effects and parameter meanings when relevant.
- Do not document generated code.
- A brief factual comment is enough for a simple member.
- Do not write misleading boilerplate or repeat another description.

**STYLE-002 — Order inside a class (MUST).**
- Fields used by a constructor come before the constructor.
- Group other members by behavior. Do not order them public-first or private-first.
- Do not reorder existing members without a reason.
- A framework requirement overrides this order only through a rule that says so.

**STYLE-003 — One main type per file (MUST).**
- A production source file has one primary type.
- An interface and its implementation live in separate files.
- Private helper types may stay with their owner.
- Enums may share one file, as the language file says.
- Generated declarations keep their generated place.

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
