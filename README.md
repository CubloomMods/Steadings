# Steadings

Landmark structures with **residents** for Minecraft 1.21.1 (NeoForge). A structure has named resident slots, and every pack decides in one JSON file who stands in them: any entity from any mod, or nobody. The mod depends only on NeoForge; it knows nothing about any other mod.

Its structures come from the mod's own jar, so Minecraft treats them as stable world generation (no "experimental settings" warning at world creation, which a loose data pack with world generation triggers).

## What it adds
- **Training Hall** (`steadings:training_hall`): a small stone hall on open ground, with a slot `trainer`.
- **Residents**: `config/steadings/residents.json` maps a slot to an entity.

```json
{ "residents": { "trainer": { "entity": "some_mod:some_npc", "nbt": {} } } }
```

A slot that is not listed has nobody. A key may also name one landmark, `"training_hall/trainer"`, which wins over the plain slot in that landmark only: two buildings that share a slot name can have different residents. A resident is persistent (never despawns), faces the door, and is placed once when the structure is generated. An unknown entity id logs a warning and places nobody.

## Rarity and switching landmarks off
Steadings does not reinvent this: its structures are ordinary world generation, so a pack that has [Cristel Lib](https://modrinth.com/mod/cristel-lib) gets `config/cristellib/steadings/structure_placement_config.json5` (spacing, separation, salt per landmark) and `structure_toggle_config.json5` (on/off), written with the defaults on the first start. Edit them to make a landmark common or rare, or remove it. Cristel Lib writes them once and keeps them: they win over the defaults in the jar, so delete a file to get new defaults after an update.

A landmark can therefore be common with one resident, and another building rare with another: rarity belongs to the structure (Cristel Lib), who lives in it to the slot (`residents.json`).

## Releasing
The jar is reproducible. Nothing has been released, so `mod_version` is the placeholder `0.0.0-dev`. To release, set the real number in `gradle.properties`, rename the "Unreleased" changelog heading, commit, and push a tag with the same number (`vX.Y.Z`). The workflow builds, tests, checks the tag, and publishes the jar with a `SHA256SUMS` file.

## For developers
`python tools/make_steadings.py` writes the structure data under `src/main/resources/data/steadings/`; `python -m unittest discover tools/tests` checks that the committed files equal its output. `./gradlew build` builds and tests the mod.
