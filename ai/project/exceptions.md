# Exceptions

Shared rules that Steadings does not follow yet. Only the owner approves an exception.

| Rules | What differs | Ends when | Status |
| --- | --- | --- | --- |
| STYLE-001 | Code under `src/test`, overriding methods and record constructors have no doc comments of their own. | The owner asks for them. | Approved by owner, 2026-12-25; extended 2026-12-26 |
| STYLE-003 | Test files hold the `@Nested` group classes that JAVA-004 asks for. | The shared Java rules name this override. | Approved by owner, 2026-12-26 |
| STYLE-003 | A test file holds the hand-written doubles and records that only its tests use, as TEST-010 asks. | The shared rules settle STYLE-003 against TEST-010. | Approved by owner, 2026-12-26 |
| JAVA-003 | `RealSpotState.at` and `RealAnchorService.at`, which asks it, return `null`: they run for single blocks in lighting and collision, where an `Optional` each time would cost speed. | A measurement shows it costs nothing. | Approved by owner, 2026-12-25; extended 2026-12-26 |
| JAVA-007, NEOFORGE-014 | `AnchorProcessor`, `LootContainerProcessor`, `LandmarkStructure`, `ResidentElement`, `GrudgeAttackGoal`, `GrudgeFleeGoal`, `LandmarkPackSource` and `LandmarkPackResources` end with what Minecraft calls them, in folders of that name. | The shared rules list these types. | Approved by owner, 2026-12-26 |
| JAVA-007 | `Landmarks`, `LandmarkInfo` and `LandmarkRef` in `api` keep their names, since other mods compile against them. | The API breaks for another reason. | Approved by owner, 2026-12-26 |
| JAVA-001 | Default values of a type, such as `Reactions.NONE`, stay on the type: in `core/constants/` they would make `core` import features. | The shared rules say where such values go. | Approved by owner, 2026-12-26 |
