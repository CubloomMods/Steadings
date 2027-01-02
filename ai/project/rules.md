# Project rules

Rules that only Steadings has. The shared rules are in `ai/standards/`.

**STEAD-001 — Verified platform (MUST).**
- Target Minecraft 1.21.1 with NeoForge 21.1.x, and Minecraft 1.20.1 with Forge 47.x.
- Check the exact versions in `gradle.properties` and the actual APIs of both before implementing.

**STEAD-002 — Native first (MUST).**
- Use registries, codecs, structure placement, entity AI, persistence and NeoForge events before custom equivalents.
- Use a mixin only when a needed extension point does not exist and the owner approves it.
- Keep native entity behavior by default. Do not build workarounds for one mod's AI without approval.
- Document third-party AI that is not supported.

**STEAD-003 — World safety (MUST).**
- Never mutate a frozen registry, and do not assume world generation runs on the server thread.
- Never carry state from one world to another.
- A chunk unload is not a death. Do not force-load chunks to maintain residents.
- Keep native structure records intact. Do not promise that native `/locate` or other mods' compasses skip destroyed landmarks.

**STEAD-004 — Bounded runtime work (MUST).**
- Do no global entity or world scans and no filesystem reads in hot paths.
- Cache validated configuration, and document when it is reloaded.
- A missing optional mod or an invalid entry fails predictably, with a message that says what to do.

**STEAD-005 — Early development (MUST).**
- Replace a superseded contract directly. Add no legacy alias or migration code without an approved need.
- Never delete or corrupt an existing world. Report compatibility risks and get approval for destructive changes.

**STEAD-006 — Tests (MUST).**
- Unit tests run without Minecraft: the game libraries are not on the test classpath.
- Check world generation, chunk reload, restart, duplicates, anchor destruction and AI in disposable worlds when the change touches them.
- Never read or change the owner's saves.
- Run `./gradlew build` before reporting a change as done.

**STEAD-007 — Work and releases (MUST).**
- Planned features in the docs are not implemented features. Inspect the branch before editing.
- The owner approves scope, architecture and exceptions.
- Do not push, merge, tag, release or create issues without the owner's approval.
- A pull request does not change the mod version.
- Keep `README.md` written for players and modpack creators.

**STEAD-008 — Two game versions (MUST).**
- The shared NeoForge rules also apply to the Forge module, with Forge's own classes where they name NeoForge's.
- Code that does not use Minecraft goes in `common/`, which compiles for Java 17.
- Minecraft code that is the same on both versions goes in `modules/minecraft/`, which each version compiles.
- A value that differs between versions is a parameter. Behaviour that differs is an interface in `common/`, or a class in each version.
- A feature change reaches both versions in the same pull request, or its task says why not.

**STEAD-009 — Modpacks can change it (MUST).**
- What a modpack would change is configurable by config, datapack or resource pack.
- Its default looks and works well without any pack.
