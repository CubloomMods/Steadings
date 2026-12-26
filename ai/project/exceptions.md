# Exceptions

Shared rules that Steadings does not follow yet. Only the owner approves an exception.

| Rules | What differs | Ends when | Status |
| --- | --- | --- | --- |
| STYLE-001 | Test classes, overriding methods and record constructors have no doc comments of their own. | The owner asks for them. | Approved by owner, 2026-12-25 |
| JAVA-003 | `RealSpots.at` and `RealAnchorLookup.at`, which asks it, return `null`: they run for single blocks in lighting and collision, where an `Optional` each time would cost speed. | A measurement shows it costs nothing. | Approved by owner, 2026-12-25; extended 2026-12-26 |
