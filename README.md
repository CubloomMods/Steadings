# Steadings

Landmark structures with **residents** for Minecraft 1.21.1 (NeoForge). A structure has named resident slots, and every pack decides in one JSON file who stands in them: any entity from any mod, or nobody. The mod depends only on NeoForge; it knows nothing about any other mod.

Its structures come from the mod's own jar, so Minecraft treats them as stable world generation (no "experimental settings" warning at world creation, which a loose data pack with world generation triggers).

## What it adds
- **Training Hall** (`steadings:training_hall`): a small stone hall on open ground, with a slot `trainer`.
- **Residents**: `config/steadings/residents.json` maps a slot to an entity.

```json
{ "residents": { "trainer": { "entity": "some_mod:some_npc", "nbt": {} } } }
```

A slot that is not listed has nobody. A resident is persistent (never despawns), faces the door, and is placed once when the structure is generated. An unknown entity id logs a warning and places nobody.

## Releasing
The jar is reproducible. Nothing has been released, so `mod_version` is the placeholder `0.0.0-dev`. To release, set the real number in `gradle.properties`, rename the "Unreleased" changelog heading, commit, and push a tag with the same number (`vX.Y.Z`). The workflow builds, tests, checks the tag, and publishes the jar with a `SHA256SUMS` file.

## For developers
`python tools/make_steadings.py` writes the structure data under `src/main/resources/data/steadings/`; `python -m unittest discover tools/tests` checks that the committed files equal its output. `./gradlew build` builds and tests the mod.
