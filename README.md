# Steadings

Inhabited **landmarks** for Minecraft 1.21.1 (NeoForge), made for modpack creators. You bring a structure template and a small JSON file; Steadings makes it generate in the world and puts your residents in it: any entity from any mod. No Java, no datapack and no rebuilding. The mod depends only on NeoForge.

Steadings generates **nothing** until you configure a landmark.

## Make a landmark
1. Build it in game and save it with a structure block. Where a resident should stand, put another structure block in **DATA** mode with the metadata `steadings:<slot>`, for example `steadings:trainer`. Place one **Landmark Anchor** (`/give @s steadings:anchor`) where players must dig or blow up to destroy the landmark, see below.
2. Copy the saved file from `<world>/generated/<namespace>/structures/` to `config/steadings/templates/`.
3. Add `config/steadings/landmarks/<id>.json`. The structure is called `steadings:<id>`. Template paths use lower case letters, digits, `_`, `-`, `.` and `/`.
4. Restart the server, or reopen the world.

```json
{
  "template": "watchtower.nbt",
  "biomes": ["#minecraft:is_forest", "minecraft:plains"],
  "spacing": 24,
  "separation": 8,
  "residents": {
    "trainer": { "entity": "minecraft:villager", "nbt": "{CustomName:'\"Trainer\"'}" }
  }
}
```

The first start creates both `config/steadings/` folders. Steadings ships no structure of its own: every landmark is one you make.

To check it, create a new world (or travel somewhere new) and run `/locate structure steadings:watchtower`. The log names every file it skipped and why.

| Field | Default | Meaning |
| --- | --- | --- |
| `template` | one of the two | File in `config/steadings/templates/` |
| `variants` | one of the two | Several templates with weights, see below |
| `biomes` | required | Biome ids and `#tags`. Missing ones are skipped and named in the log |
| `enabled` | `true` | `false` stops it generating |
| `spacing` | `32` | Average distance between landmarks, in chunks (1 to 4096) |
| `separation` | `8` | Least distance between copies of this landmark, in chunks; smaller than `spacing` |
| `minDistance` | `4` | Least distance to a different Steadings landmark, in chunks (0 to 16), see below |
| `salt` | from the id | Number that shuffles positions, `0` or more |
| `frequency` | `1.0` | Chance (0 to 1) that a possible spot is used |
| `terrainAdaptation` | `beard_thin` | `none`, `beard_thin`, `beard_box`, `bury` or `encapsulate` |
| `heightmap` | `world_surface_wg` | `world_surface_wg`, `ocean_floor_wg`, or `none` |
| `yOffset` | `0` | Moves the landmark up or down. At `0` the template's bottom layer replaces the top block of the ground under its middle. With `none` the bottom layer is at height `yOffset - 1` |
| `maxHeightDifference` | `10` | How uneven, in blocks, the ground under it may be (0 to 384). `-1` allows anything, see below |
| `allowWater` | `false` | Whether it may generate on water or lava, for ships and docks; only with `world_surface_wg`, see below |
| `residents` | none | Slot name to `entity` and the optional resident settings, see below |
| `exclusionZone` | none | Keep away from one other structure set, see below |

`nbt` is SNBT text, as in `/summon`. It is applied after the game's own spawn setup, so it wins over random equipment or variants. `id`, `UUID`, `Pos`, `Motion`, `Rotation`, `OnGround`, `Passengers`, `PersistenceRequired` and leashes belong to Steadings and are ignored.

### Residents
```json
"residents": {
  "guard": { "entity": "minecraft:iron_golem", "respawnSeconds": 600 }
}
```

- Each marker is one resident: two `steadings:guard` markers give two guards. A marker whose name has no entry stays empty.
- A resident keeps its normal behaviour unless you set otherwise (below), and never despawns. It arrives when the area around its marker is first loaded.
- Without `respawnSeconds`, a dead resident is not replaced. With it (1 or more), a new one comes that long after the death, the next time the marker's chunk is loaded. The time is game time, so it does not run while the server is off.
- Only a death counts. Unloading, changing dimension or wandering off do not, and a resident that turns into something else (a villager struck by lightning) keeps its place.
- A resident that disappears without dying is not replaced: captured by an item, removed by another mod, or a hostile mob removed by Peaceful difficulty. Entities that cannot die, such as boats, are never replaced.
- Without `respawnSeconds`, a slot gets **one spawn attempt**. If the game or another mod refuses it, or the entity's mod is missing, the slot stays empty for good in that landmark, even after you fix the cause, and the log warns. With `respawnSeconds` the spawn is tried again after that long.
- A landmark keeps the residents it generated with: editing the file changes only landmarks generated afterwards.

### Variants
One landmark can look different from place to place:

```json
{
  "variants": [
    { "template": "camp/tents.nbt", "weight": 6 },
    { "template": "camp/palisade.nbt", "weight": 3 },
    { "template": "camp/ruined.nbt" }
  ],
  "biomes": ["#minecraft:is_taiga"],
  "residents": { "trader": { "entity": "minecraft:villager" } }
}
```

- `weight` is a whole number from 1 to 10000, `1` by default. Above, the tents are 6 places in 10.
- Every variant is the same landmark: one id, one `/locate` name, the same residents and rules. A variant gives a resident only where it has that marker.
- Which variant and which of the four rotations a place gets comes from the world seed, the landmark id and the chunk, so it is the same every time.
- Each template may be listed once. If any one is missing or broken, the whole landmark is skipped, so the mix is never changed behind your back.

### Where it generates
A landmark is centred on its chunk. A spot Minecraft offers is left empty when:

- the biome under its middle is not in `biomes`;
- there is water or lava where it would stand, unless `allowWater` is `true`. The same samples as below are looked at, so a narrow stream between them goes unnoticed. With `"heightmap": "ocean_floor_wg"` it stands on the sea floor and this does not apply;
- the ground is too uneven: the highest and lowest ground sampled under the building, after rotation, differ by more than `maxHeightDifference`. Samples are about 8 blocks apart, at most 5 to a side, so a narrow ravine between them goes unnoticed. Raise the number or use `-1` for buildings meant to stand on cliffs;
- the building would not fit between the bottom and the top of the world;
- another Steadings landmark has the better claim to it, see [Other structures and density](#other-structures-and-density).

Nothing is flattened to make room; `terrainAdaptation` shapes the edges as for any structure. `maxHeightDifference` does not apply with `"heightmap": "none"`. In the Nether the surface heightmaps measure the roof, so use `"heightmap": "none"` there.

A file with a mistake is skipped and the log says which field is wrong; the other landmarks and the world still load.

### Resident settings
Everything here is optional. A resident without these fields behaves exactly like the same mob anywhere else.

| Field | Default | Meaning |
| --- | --- | --- |
| `entity` | required | Entity id, from Minecraft or any mod |
| `nbt` | none | Extra entity data, as above |
| `respawnSeconds` | none | Seconds until a dead resident is replaced, `1` or more |
| `combat` | `native` | `native`, `passive` or `defensive` |
| `homeRadius` | none | How far from its marker it likes to stay, `4` to `128` blocks |
| `protectFrom` | `[]` | Any of `hostile_mobs`, `players`, `environment` |
| `dropLoot` | `true` | `false`: dies without dropping items or experience |

**`combat`** only decides whom a mob may pick as its target. It never gives a mob new attacks.
- `native`, the default, is usually what you want: an iron golem already guards against monsters.
- `passive` never picks a target, not even whoever hits it.
- `defensive` only goes after whoever just hurt **it**. It does not protect other residents, and a mob that cannot fight (a villager, a cow) still cannot.
- Some attacks do not use a target and still happen: slimes and magma cubes hurt on touch, a creeper can be lit, and wardens, hoglins, zoglins and some modded mobs choose targets their own way. An enderman may look angry without attacking.

**`homeRadius`** is a preference, not a fence.
- The mob wanders inside the area and walks back when it finds itself outside.
- Villagers still walk to their bed, job site and meeting point, wherever those are, and any mob can be pushed, led or frightened away.
- A guard does not chase what is outside the area, so it will not answer an archer standing there.
- It works for mobs that walk with Minecraft's usual pathfinding. Slimes, bats, ghasts and the like are not brought back, and the log says so.
- It applies in the landmark's dimension only. Leading a resident on a lead removes it until the resident is next loaded.

**`protectFrom`** stops damage and knockback. It does **not** stop mobs from targeting or chasing the resident.
- `players`: anything a player is responsible for, including arrows, TNT they lit and machines acting as a player.
- `hostile_mobs`: mobs Minecraft counts as enemies, such as zombies, skeletons, creepers and spiders. A modded monster that is not marked as one is not covered.
- `environment`: damage no living thing is responsible for: falls, fire, lava, drowning, suffocation, cactus, lightning, falling blocks, dispenser arrows, and the ticks of poison and wither, even when a monster caused them.
- Damage from any other creature (a wolf, a pet, a bee, a golem) is none of the three and still hurts.
- A blocked hit does not provoke: a protected golem does not fight back against it.
- Creative players, `/kill` and the void always work.
- Protection holds only while the resident is the entity you named. A protected villager that becomes a zombie villager or witch can be killed, and is protected again once cured. Avoid `nbt: "{Invulnerable:1b}"`, which follows the mob into those forms.

**`dropLoot: false`** removes **everything** the death would drop, plus its experience. That includes anything players gave the resident or it picked up, such as equipment or the contents of a donkey's chest, so do not use it on a resident players can hand things to. It does not change trading, shearing, eggs or other things a mob produces while alive.

The other settings stay with a resident that turns into another mob. Riders and mounts that arrive with a resident are not residents and get none of them.

Examples:
```json
"residents": {
  "merchant": { "entity": "minecraft:villager", "homeRadius": 12, "protectFrom": ["hostile_mobs", "environment"] },
  "guard": { "entity": "minecraft:iron_golem", "homeRadius": 24, "respawnSeconds": 600, "dropLoot": false },
  "watchdog": { "entity": "minecraft:wolf", "combat": "defensive", "homeRadius": 16, "protectFrom": ["environment"] }
}
```

## The anchor and destroying a landmark
Every generated landmark is remembered in the world's save. Removing its anchor, whether a player breaks it, an explosion takes it or a command replaces it, **destroys** the landmark for good:

- Steadings no longer reports it to mods that look for landmarks, such as a compass using the API below.
- Residents already there stay alive and keep their settings. Nobody respawns.
- The building stays. Nothing is removed or rebuilt, and placing a new anchor does not restore it.

Use at most one anchor per template; a template with more is skipped. Without one the landmark works but cannot be destroyed. Hide the anchor or show it off, as your pack needs. It drops nothing and pistons cannot move it.

Minecraft's `/locate` and compasses from other mods still find a destroyed landmark, because Steadings leaves the game's structure records alone.

## For mod developers
`com.steadings.api.Landmarks` answers on the server thread, from saved state, without loading chunks:

```java
Optional<LandmarkInfo> nearest = Landmarks.findNearest(level, ResourceLocation.parse("steadings:watchtower"), pos, 2000);
LandmarkStatus status = Landmarks.status(server, nearest.orElseThrow().ref());   // ACTIVE, DESTROYED or UNKNOWN
```

A landmark is known once the chunk it starts in has been loaded. To search unexplored land, use Minecraft's structure search (`ChunkGenerator.findNearestMapStructure`), build a `LandmarkRef` from the dimension, the type and the chunk of the result, and skip it if its status is `DESTROYED`. `UNKNOWN` does not mean destroyed.

## Other structures and density
`spacing` and `separation` space copies of **the same** landmark. `minDistance` keeps different Steadings landmarks apart and does nothing between copies of one:

- Two different landmarks do not start closer than the larger of their `minDistance` values, measured in chunks as a square. `0` on both turns it off.
- When two could, one of them wins, picked from the world seed and the two positions. It does not matter which was explored first.
- The loser does not generate, even in the rare case where the winner itself then loses to a third, or is kept out by its own `exclusionZone`. A few spots stay empty.
- It compares starting chunks, **not the size of the buildings**. At the default of `4`, two templates up to 48 blocks wide cannot touch; larger ones need a larger number.
- It does not look at villages or other mods' structures.

The numbers add up. Each landmark has one possible spot in every `spacing` × `spacing` chunks (at `32`, one per 512 × 512 blocks, before biomes, terrain and `frequency`), so ten such landmarks are up to ten times as many buildings.

### Same seed, same places
With the same world seed, landmark files, templates, installed mods and datapacks, the same places generate the same way, whatever order the world is explored in and however often the server restarts. Changing any of those, including adding one landmark, can change what generates in **new** chunks. A mod or datapack that replaces the terrain generator is only covered as far as its height and biome answers are themselves repeatable.

Minecraft's exclusion zone can keep a landmark away from **one** structure set:

```json
"exclusionZone": { "otherSet": "minecraft:villages", "chunkCount": 10 }
```

- No landmark starts within `chunkCount` chunks (1 to 16, in a square) of a spot where that set could start, even if nothing generated there.
- It compares starting chunks only, not the size of either building, and makes the landmark rarer.
- The set must come from Minecraft or from an installed mod, under that mod's id. Anything else, including other Steadings landmarks (use `minDistance`) and datapack-only sets, is ignored with a warning, because a missing set would stop the world from loading.

## Good to know
- The template's **north side is its front**: residents face that way, however the landmark is rotated.
- Changes need a restart or reopening the world. `/reload` does not apply them.
- A crash between two saves can lose or double a resident, as it can any entity.
- Chunks that already exist do not change. A removed or disabled landmark stays where it was built, but `/locate` no longer finds it.
- A structure block saves up to 48 blocks a side. Templates from other tools generate whole up to 240 blocks wide; wider ones can lose parts, and the log warns.
- A template is placed as it is. Jigsaw blocks in it become their "turns into" block; no further pieces are attached.
- Clients and servers both need Steadings installed. Only the server needs the config files.
- A landmark whose anchor was removed by a tool that bypasses normal block changes is noticed when its chunk next loads.

## Releasing
The jar is reproducible. To release, set the number in `gradle.properties` and add a `## X.Y.Z` section to the changelog, merge that into `main`, then tag the merged commit `vX.Y.Z` and push the tag. The workflow builds, tests, checks the tag, and publishes the jar with a `SHA256SUMS` file and that changelog section as the release notes.

Each changelog section groups its bullets under `### Added`, `### Changed`, `### Fixed` or `### Removed`, using only the headings that have entries.

## For developers
`./gradlew build` builds and tests the mod.
