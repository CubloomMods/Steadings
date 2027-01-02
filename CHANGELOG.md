# Changelog

## Unreleased

### Added
- `foundation` chooses what goes into the gap under a building: how deep, which blocks, or nothing.
- The `island` foundation style puts a floating island's underside under a raised building.
- The ground slopes away from a raised building, as steeply as `foundation.slope` says.
- `keepOut` and `keepOutMargin` choose which terrain features a landmark keeps out, and how far.

### Changed
- The gap under a building gets the ground's soil and rock, not one block all the way down.
- A gap under a thin shelf of terrain is now filled too.

### Fixed
- Ores and patches of stone, dirt and gravel no longer replace a landmark's blocks.
- Water and lava springs no longer open in or against a landmark.

## 0.4.2 - 2026-12-30

### Added
- `noMonsterSpawns` stops monsters spawning in and around a landmark that asks for it.

## 0.4.1 - 2026-12-30

### Fixed

- Worlds and servers with very large building templates now load much faster.

## 0.4.0 - 2026-12-28

### Added
- Steadings now also runs on Minecraft 1.20.1, with Forge 47.4 or newer.
- Landmarks can have a `name`, and `{landmark}` puts it in reaction messages and commands.
- A `say` reaction can tell the whole server, such as who destroyed a landmark.
- `template` can use a building from an installed mod or datapack, without copying the file.
- `"block": "keep"` turns a block already in your building into the anchor.
- `clear` empties space above, below and around a building, such as inside a hill.
- Gaps under a building are now filled with the ground around it.
- `rotation` and `step` choose which way a building faces and when it generates.
- `/steadings position` shows a block's position, ready to paste into the landmark file.
- `/steadings timing` shows how long spots take to check and why they are refused.
- `/steadings info` and `check` show which template a landmark uses.
- Datapacks and mods can read `/steadings locate` results from command storage `steadings:locate`.
- Server settings `locateRadius` and `locateTickMillis` limit how far and hard player searches work.
- Residents have new settings: `facing`, `homeSpeed`, `chaseRange` and `flee`.
- Reactions can limit reinforcements and set the range of a landmark's standing.
- Anchors can set how long sides burn or wither, and how often particles and sounds appear.

### Changed
- Worlds and landmark files from 0.3.0 do not work: rewrite your files and start new worlds.
- Residents, loot and the anchor are placed by position in the landmark file.
- Structure block markers, renamed chests and anchor blocks saved in a building no longer count.
- `spacing` is now the only rarity setting: the least chunks between two copies, `16` by default.
- Different landmarks may stand side by side; they are only kept from overlapping.
- `placeOn` and `terrain` replace `heightmap`, `allowWater`, `terrainAdaptation` and `maxHeightDifference`.
- Buildings cope better with land: small water is allowed, and drops up to 24 blocks.
- `/steadings locate` run by a player searches in the background and answers when done.
- Searches are faster for landmarks that allow only a few biomes.
- A resident's death saves the world at once only if its landmark has reactions.
- NeoForge must be 21.1.268 or a newer 21.1 build, on Minecraft 1.21.1.
- Jar names now include the loader and Minecraft version.

### Fixed
- A broken landmark or loot table file no longer crashes the server.
- One unreadable saved landmark no longer loses the others.
- Lakes are now kept off landmarks across chunk borders too.
- A `drops` table listing `steadings:anchor` now drops the anchor item.

### Removed
- Settings `separation`, `frequency`, `minDistance`, `exclusionZone` and `salt`.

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
