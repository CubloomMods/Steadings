# Changelog

## 0.4.0 - 2026-12-28

### Added
- A `say` reaction can tell the whole server, such as who destroyed a landmark.
- A landmark can have a `name`, which `{landmark}` puts in messages and commands.
- Minecraft 1.20.1 with Forge 47.4 is supported.
- `/steadings locate` saves its result in command storage `steadings:locate`, for datapacks and other mods.
- `locateRadius` server setting: how far a player's `/steadings locate` searches, 10000 blocks by default.
- `locateTickMillis` server setting: the most time searches take of each tick, 25 ms by default.
- `"block": "keep"` makes a block already in the building the anchor.
- `template` can name a building shipped by an installed mod or datapack, without copying it.
- `/steadings info` and `check` name the template a landmark uses.
- `clear` empties blocks above, below and around a building, so no hill hangs over it.
- Gaps under a building are filled with the ground below them.
- `/steadings timing` says how long a landmark's spots take to check and why they are refused.
- `/steadings position` gives a block's position in a landmark, ready for the landmark file.
- `rotation` and `step` settings for a landmark's building.
- Resident settings `facing`, `homeSpeed`, `chaseRange` and `flee`.
- Reaction limits for where reinforcements appear, how many live and the standing range.
- Anchor settings for how long a side burns or withers, and how far and often particles and sounds show.

### Changed
- Requires NeoForge 21.1.268 or newer 21.1 on Minecraft 1.21.1.
- Jar names say the loader and Minecraft version, such as `steadings-forge-1.20.1`.
- `spacing` is now the least distance between copies, `16` chunks by default, and the only rarity setting.
- Different landmarks are only kept from overlapping.
- `placeOn` and `terrain` replace `heightmap`, `allowWater`, `terrainAdaptation` and `maxHeightDifference`.
- A building stands at the middle height of its middle and corners, and refuses drops over 24 blocks.
- Ponds, rivers and one ocean corner no longer refuse a building on the ground.
- A player's `/steadings locate` searches over several ticks and returns `1`, not the distance.
- Searching for landmarks limited to few biomes is faster.
- Residents are placed with `at` positions in the landmark file, not with structure block markers.
- `loot` entries give a `table` and container positions; renamed chests no longer count.
- The anchor goes at `anchor.at` in the landmark file; a placed anchor block no longer counts.
- Worlds and landmark files made with 0.3.0 are not supported: rewrite your files and use new worlds.
- A resident's death forces a save only when its landmark has reactions, and only Steadings' data.

### Fixed
- A `drops` table that lists `steadings:anchor` now drops the anchor item.
- A lake next to a landmark is refused across a chunk edge too.
- One unreadable saved landmark no longer loses the state of the others.
- A landmark or loot table that fails to load no longer crashes the server.

### Removed
- `separation`, `frequency`, `minDistance`, `exclusionZone` and `salt` settings.

## 0.3.0 - 2026-12-25

### Added
- Reactions: a landmark file says what happens when residents are `attacked` or `died`.
- Reactions when a landmark is `destroyed`.
- Reaction actions: `say`, `favor`, `attack`, `flee`, `leave`, `spawn` and `command`.
- Reaction rules can have conditions, `once` and cooldowns.
- Standing: each landmark remembers a number for each player, which rules can ask about.
- A landmark can make its anchor any one-piece block (`anchor`), with that block's own behaviour.
- Anchors can change hardness, mining tool, blast resistance, drops, light, fire, sounds and particles.
- Each anchor side can do contact damage: cactus, fire, lava, wither or magma.
- Anchors can make players sink, or swallow them like powder snow.
- Some anchor settings use mixins, so mods changing the same game code could interfere.
- `/steadings locate <landmark>` finds the nearest landmark that has not been destroyed.
- Loot: rename a container `steadings:<name>` in a template to fill it from a loot table.
- The `loot` field in the landmark file gives each container name its table.
- Your own loot tables in `config/steadings/loot_tables/`, loaded without a datapack as `steadings:<path>`.
- Landmarks can have several templates with weights (`variants`).
- Landmarks are left out on uneven ground (`maxHeightDifference`, default 10).
- Landmarks no longer generate on water or lava unless `allowWater` is set.
- Minecraft's lava lakes no longer cut into landmarks.
- Different Steadings landmarks keep their starting points apart (`minDistance`, default 4 chunks).
- Steadings buildings are never placed overlapping one another.
- `/steadings validate`, `list`, `info` and `check` help find why a landmark is wrong or missing.
- An optional example landmark to copy, with a template, loot table and reactions.
- A server can validate landmark files and exit, without loading a world.

### Changed
- Landmarks generate as `steadings:landmark` instead of `minecraft:jigsaw`.
- For the same seed, places, rotations and buildings differ from 0.2.0.
- A building is now centred on its chunk.
- Mod developers must import `LandmarkStatus` from `com.steadings.api.PublicEnums`.
- Worlds made with 0.2.0 load, and what was built stays.
- A landmark only partly generated in 0.2.0 can stay unfinished, as templates are renamed.
- Template file names must be lower case resource paths.
- Templates up to 240 blocks wide generate whole (was 128).

### Removed
- Jigsaw expansion: jigsaw blocks in a template no longer attach further pieces.

## 0.2.0 - 2026-12-23

### Added
- Optional resident settings: `combat` (`passive` or `defensive`), `homeRadius`, `protectFrom` (players, hostile mobs, environment) and `dropLoot`. Residents behave natively without them.
- Residents can respawn: `respawnSeconds` on a resident, off by default.
- Generated landmarks are remembered in the world save. Removing a landmark's `steadings:anchor` block destroys it for good.
- A public API (`com.steadings.api`) to find active landmarks and check whether one was destroyed.
- Landmarks are defined in `config/steadings/landmarks/<id>.json`, with templates in `config/steadings/templates/`.
- Each landmark sets biomes, spacing, separation, frequency, terrain handling and resident slots.
- A landmark can be switched off.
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

## 0.1.0 - 2026-12-22

### Added
- Training Hall (`steadings:training_hall`): a small placeholder stone hall with a `trainer` resident slot.
- The Training Hall generates every 24 chunks, at least 8 apart, in 17 land biomes.
- Residents: `config/steadings/residents.json` sets which entity stands in each slot.
- Slots can be set per landmark (`landmark/slot`), and a sample file is written when missing.
- A resident spawns once, faces the door and never despawns.
- `steadings:resident_element` structure pool element: a structure block in DATA mode with metadata `steadings:<slot>` marks a resident slot.
- With Cristel Lib, each landmark's rarity can be changed or the landmark switched off.
