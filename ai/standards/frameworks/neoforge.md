# Java 21 / NeoForge

Only what a Minecraft NeoForge mod forces, where compatible with its Minecraft and NeoForge version. The mod owns its registry names and persistence details.

<!-- standards-requires: languages/java.md, architectures/feature-first.md, architectures/state-and-contracts.md, architectures/clean.md -->

**NEOFORGE-001 — Mod folder layout (MUST).**
- Clean Architecture is feature-first, not as top-level presentation/domain/data folders.
- Put the features of FEAT-001 under `features/`, reusable independent capabilities/infrastructure under `shared/`, and composition/entry points at `app/` or an equivalent mod root.
- Each implemented feature groups its domain rules, data/persistence adapters, platform integration or API only as needed.
- A feature holds only `domain/`, `data/`, `game/`, `client/` and its `Slice`, however small.
- A feature has no parts. A folder that needs its own layers is a feature, listed in the FEAT-001 table.
- Inside them, files sit in the folders of JAVA-007 and NEOFORGE-014.
- The `Slice` of a feature sits at its root.
- `domain/` holds plain objects and their logic without Minecraft. `game/` holds what talks to the game.
- Respect dependency direction into business contracts.
- Avoid cyclic feature imports.
- A published API package that other mods compile against keeps its name and place.
- Do not add empty layer folders or wrappers for trivial native APIs.

```text
src/main/java/com/example/mod/
  ModEntry.java
  app/
    ModRegistrations.java
  features/
    landmark/
      LandmarkSlice.java
      domain/
        entities/
          LandmarkEntity.java
        repositories/
          LandmarkRepository.java
        usecases/
          ClaimLandmarkUseCase.java
          ClaimLandmarkParams.java
      data/
        models/
          LandmarkModel.java
        repositories/
          SavedLandmarkRepository.java
      game/
        handlers/
          LandmarkLoadHandler.java
    resident/
      ResidentSlice.java
      domain/
      data/
      game/
  core/
    constants/
  shared/
    config/
    platform/
```

The example depicts ownership, not a mandatory folder/file count. Feature public APIs must not expose internal implementation details merely for convenience.

**NEOFORGE-002 — When an operation gets its own class (MUST).**

This narrows CLEAN-003 for NeoForge mods.

- A decision about one object's state lives on that object.
- A multi-step operation, such as charge, run, verify and refund, gets its own use-case class with no Minecraft imports and a test.
- Everything else stays in the class that talks to Minecraft.

**NEOFORGE-003 — Errors must not take down the server (MUST).**

This narrows STATE-004 for NeoForge mods.

- Catch a runtime error where the mod calls another mod's code or acts on pack-provided content while the game runs.
- Log it with what was being done, treat that operation as failed and keep the server running.
- Everywhere else, log and rethrow.

**NEOFORGE-004 — Native registration and lifecycle (MUST).**
- Use NeoForge-native DeferredRegister, event buses and lifecycle callbacks for registration and initialization.
- Keep lifecycle and client/server callbacks in appropriate adapters/composition modules, not in business/domain logic.
- Do not invent a parallel registry framework or rely on unsafe static initialization order.

**NEOFORGE-005 — Typed cross-feature collaboration (MUST).**
- Features coordinate through typed public contracts, events or explicit application orchestration, not by reading each other's mutable internals.
- Use native event mechanisms when adequate.
- Do not create an event bus solely to hide direct calls.

**NEOFORGE-006 — Native world persistence (MUST).**
- Use native Minecraft SavedData, existing codecs and registry-aware serialization for durable world/level state.
- Clearly define identity, lifecycle, migration/versioning requirements and dirty-state marking.
- When relevant, verify save/reload across restart, dimension changes and conversions.
- Avoid ad hoc external files for ordinary world state.

**NEOFORGE-007 — Server-authoritative state (MUST).**
- Gameplay and persistent state are server-authoritative.
- Keep client-only rendering, UI and initialization out of common/dedicated-server class loading.
- Route client requests through validated network paths; do not trust client state.
- Test dedicated-server loading where platform behavior warrants it.

**NEOFORGE-008 — Validate datapack input (MUST).**
- Datapack and modpack definitions pass typed parsing and meaningful domain validation before registration/use.
- Diagnostics identify invalid records and actionable causes without dumping untrusted content.
- Where safe, isolate or reject invalid entries rather than corrupting valid definitions or crashing the server by default.

**NEOFORGE-009 — Native configuration and data-driven extension (MUST).**
- Prefer native configuration and data-driven extension points (JSON/SNBT/datapacks) to hardcoded modpack-specific integrations.
- Define stable typed config contracts, defaults and reload behavior consistent with the NeoForge lifecycle.
- Do not build a speculative custom scripting language.

**NEOFORGE-010 — Bounded tick work (MUST).**
- Budget per-tick work.
- Avoid eager chunk loading, unbounded scans and blocking operations on the game thread.
- Favor event-driven updates, stable indexes and bounded/deferred processing with lifecycle-correct cleanup.
- Design for the worst case of realistic world sizes, and check limits with tests (TEST-014).
- Preserve deterministic world-generation constraints.

**NEOFORGE-011 — Unit and runtime verification (MUST).**
- Use JUnit for meaningful pure domain, parser, codec and selection tests.
- When relevant, verify registration, world lifecycle, dedicated server compatibility, save/load and gameplay on a supported NeoForge runtime.
- Do not attempt to mock the whole engine; deterministic fixtures and targeted runtime smoke tests are preferred.

**NEOFORGE-013 — Behaviour that needs a player (MUST).**
- Test it with a real client on a throwaway server before calling it something only the developer can check.
- Point both runs at new game folders with an init script, and join with `--quickPlayMultiplayer`.
- Bind the server to `127.0.0.1` with `online-mode=false`, and drive the game with RCON commands.
- Keep away from the world spawn when a test needs chunks to unload and load again.
- Run the same scenarios against the base branch, so that the change has something to compare with.
- Never use the developer's worlds, and stop every process the test started.
- Leave to the developer how it looks and feels.

**NEOFORGE-012 — Gradle tooling (MUST).**
- Use Gradle for build, test and analysis.
- Format and analyze as JAVA-005 says.

**NEOFORGE-014 — Types of a mod (MUST).**

These add to JAVA-007.

| Type | What it is |
| --- | --- |
| `Item`, `Block`, `Command` | The game thing of that name |
| `Payload` | A network message |
| `Slice` | Registers one feature |
| `Menu` | The game's inventory menu |
| `Codec` | How something is saved or sent |
| `Registry` | Registers things, or holds what others add |
| `Screen`, `Widget`, `Renderer` | What the player sees |
| `Mixin`, `Accessor` | Code injected into the game's classes |
