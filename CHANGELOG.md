# Changelog

## Unreleased

### Added
- Reactions: a landmark file can say what happens when a resident is `attacked` or `died` and when the landmark is `destroyed`: `say`, `favor`, `attack`, `flee`, `leave`, `spawn` and `command`, with conditions, `once` and cooldowns.
- Standing: each landmark remembers a number for each player, which rules can ask about.
- A landmark can disguise its anchor as any full solid block, with its own sounds, ambient sound and particle, and set its hardness, blast resistance, mining tool and light, and make it hurt on contact or let players sink into it (`anchor`). The disguise glows, makes particles and noises and, for Minecraft's blocks, burns, softens falls and holds plants as its block does. A disguised anchor drops what its block drops, or what `anchor.drops` names, and burns as its block does (`anchor.flammable` overrides). `anchor.quicksand` makes it swallow like powder snow. Grass, mycelium, dirt, nylium, redstone ore and copper disguises change as their blocks do, and sand, gravel and concrete powder disguises fall, taking the landmark's position with them. A soul sand disguise slows.
- Trial: `anchor.real` makes the anchor the block itself, of any kind in one piece, and `anchor.contactType` lets contact damage be fire or wither. A real anchor can be `quicksand`, have its own `light` and be made `flammable` or not, which use mixins.
- `/steadings locate <landmark>` finds the nearest landmark that has not been destroyed.
- Loot: a container renamed `steadings:<name>` in a template is filled from the loot table that `loot` in the landmark file gives that name.
- Your own loot tables in `config/steadings/loot_tables/`, loaded without a datapack as `steadings:<path>`.
- Landmarks can have several templates with weights (`variants`).
- Landmarks are left out on uneven ground (`maxHeightDifference`, default 10).
- Landmarks no longer generate on water or lava unless `allowWater` is set.
- Different Steadings landmarks keep their starting points apart (`minDistance`, default 4 chunks).

### Changed
- Landmarks generate as their own structure type, `steadings:landmark`, instead of `minecraft:jigsaw`. For the same seed, places, rotations and buildings differ from 0.2.0.
- A building is now centred on its chunk.
- A world made with 0.2.0 loads, and what was built stays. A landmark only partly generated there can stay unfinished, because its template is now stored under another name.
- Template file names must be lower case resource paths.
- Templates up to 240 blocks wide generate whole (was 128).

### Removed
- Jigsaw expansion: jigsaw blocks in a template no longer attach further pieces.

## 0.2.0

### Added
- Optional resident settings: `combat` (`passive` or `defensive`), `homeRadius`, `protectFrom` (players, hostile mobs, environment) and `dropLoot`. Residents behave natively without them.
- Residents can respawn: `respawnSeconds` on a resident, off by default.
- Generated landmarks are remembered in the world save. Removing a landmark's `steadings:anchor` block destroys it for good.
- A public API (`com.steadings.api`) to find active landmarks and check whether one was destroyed.
- Landmarks are defined by files: `config/steadings/landmarks/<id>.json` with a structure template in `config/steadings/templates/`. Each sets its biomes, spacing, separation, frequency, terrain handling and resident slots, and can be switched off.
- Resident `nbt` is SNBT text and is applied after the game's own spawn setup.
- Broken definitions and templates are skipped and reported; the rest load.
- A landmark can keep away from one vanilla or mod structure set with `exclusionZone`.

### Changed
- Clients now need Steadings installed, because it adds a block.
- Residents are no longer tied to a small area around their marker.
- Residents spawn when their marker is first loaded, not during world generation.

### Removed
- The built-in Training Hall. Steadings ships no structure.
- `config/steadings/residents.json`; residents are now part of each landmark file.
- Rarity and on/off settings through Cristel Lib; use the landmark file.

## 0.1.0

### Added
- Training Hall (`steadings:training_hall`): a small stone hall with a `trainer` resident slot, built from vanilla blocks as placeholder art. It is placed every 24 chunks (at least 8 apart) in 17 land biomes.
- Residents: `config/steadings/residents.json` says which entity stands in each slot, optionally per landmark (`landmark/slot`). A sample file is written when it is missing. A resident spawns once, faces the door and never despawns.
- `steadings:resident_element` structure pool element: a structure block in DATA mode with metadata `steadings:<slot>` marks a resident slot.
- With Cristel Lib, each landmark's rarity can be changed or the landmark switched off.
