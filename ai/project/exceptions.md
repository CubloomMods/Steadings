# Exceptions

Shared rules that Steadings does not follow yet. Only the owner approves an exception.

| Rules | What differs | Ends when | Status |
| --- | --- | --- | --- |
| STYLE-001 | Test classes, overriding methods and record constructors have no doc comments of their own. | The owner asks for them. | Proposed |
| TEST-007 | A few test files also check a closely related class, such as `ReactionParserTest` for `Condition`. | Those tests get their own files. | Proposed |
| JAVA-003 | `RealSpots.at` returns `null`: it runs for single blocks in lighting and collision, where an `Optional` each time would cost speed. | A measurement shows it costs nothing. | Proposed |
