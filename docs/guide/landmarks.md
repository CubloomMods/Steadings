# Landmarks

Every setting of a landmark file and where landmarks generate.

## Fields

| Field | Default | Meaning |
| --- | --- | --- |
| `template` | one of the two | File in `config/steadings/templates/`, or an [installed template](#templates-from-installed-mods) id |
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
| `rotation` | `random` | Which way the building's front (its north side as saved) faces: `random`, `north`, `east`, `south` or `west` |
| `step` | `surface_structures` | The world generation step it is built at, by Minecraft's name, such as `underground_structures` |
| `lakeMargin` | `2` | Blocks kept between it and Minecraft's lakes, `0` to `16`. `-1` lets lakes cut into it. Next to a building close to 240 blocks wide, a large margin is not always kept. |
| `residents` | none | Slot name to `entity` and the optional resident settings, see [Residents](residents.md) |
| `loot` | none | Loot table and container positions by name, see [Loot](loot.md#loot) |
| `reactions` | none | What the landmark does about players, see [Reactions](reactions.md#reactions) |
| `exclusionZone` | none | Keep away from one other structure set, see below |
| `anchor` | none | Where the anchor is, which block it is and how it behaves, see [What the anchor is](anchor.md#what-the-anchor-is) |

`nbt` is SNBT text, as in `/summon`. It is applied after the game's own spawn setup, so it wins over random equipment or variants. `id`, `UUID`, `Pos`, `Motion`, `Rotation`, `OnGround`, `Passengers`, `PersistenceRequired` and leashes belong to Steadings and are ignored.

### Variants
One landmark can look different from place to place:

```json
{
  "variants": [
    { "template": "camp/tents.nbt", "weight": 6, "at": { "residents": { "trader": [[2, 1, 2]] } } },
    { "template": "camp/palisade.nbt", "weight": 3, "at": { "residents": { "trader": [[4, 1, 3]] } } },
    { "template": "camp/ruined.nbt", "at": { "residents": { "trader": [[3, 1, 5]] } } }
  ],
  "biomes": ["#minecraft:is_taiga"],
  "residents": { "trader": { "entity": "minecraft:villager" } }
}
```

- `weight` is a whole number from 1 to 10000, `1` by default. Above, the tents are 6 places in 10.
- Every variant is the same landmark: one id, one `/locate` name, the same residents and rules. A variant gives a resident only where its `at` places it:

```json
{ "template": "camp/tents.nbt", "at": { "residents": { "guard": [[4, 1, 2]] } } }
```
- Which variant and which of the four rotations a place gets comes from the world seed, the landmark id and the chunk, so it is the same every time.
- Each template may be listed once. If any one is missing or broken, the whole landmark is skipped, so the mix is never changed behind your back.

### Templates from installed mods
`template` can also name a building that an installed mod or datapack already ships, by its id:

```json
{
  "template": "minecraft:village/plains/houses/plains_weaponsmith_1",
  "biomes": ["minecraft:plains"],
  "residents": { "smith": { "entity": "minecraft:iron_golem", "at": [[2, 2, 5]] } }
}
```

- Nothing is copied, so you do not need the right to share the building.
- You cannot edit it: residents, loot and the anchor are placed by position in your file.
- One template is placed. A structure assembled from jigsaw pieces gives only the piece you name.
- It is checked when a server starts. A missing mod, or a position outside the building, keeps the landmark from generating, and the log says why. The `steadings.validate` run and `/steadings validate` report it too.
- Loot tables already in its containers stay, unless you give that position another one.
- Entities saved in the template appear with the building, as Minecraft places them. They are not residents: no settings, respawning or reactions.

### Where it generates
A landmark is centred on its chunk. A spot Minecraft offers is left empty when:

- the biome under its middle is not in `biomes`;
- there is water or lava where it would stand, unless `allowWater` is `true`. Minecraft's lava lakes are kept off the building; lava that other mods add in their own way is not. The same samples as below are looked at, so a narrow stream between them goes unnoticed. With `"heightmap": "ocean_floor_wg"` it stands on the sea floor and this does not apply;
- the ground is too uneven: the highest and lowest ground sampled under the building, after rotation, differ by more than `maxHeightDifference`. Samples are about 8 blocks apart, at most 5 to a side, so a narrow ravine between them goes unnoticed. Raise the number or use `-1` for buildings meant to stand on cliffs;
- the building would not fit between the bottom and the top of the world;
- another Steadings landmark has the better claim to it, see [Other structures and density](#other-structures-and-density).

Nothing is flattened to make room; `terrainAdaptation` shapes the edges as for any structure. `maxHeightDifference` does not apply with `"heightmap": "none"`. In the Nether the surface heightmaps measure the roof, so use `"heightmap": "none"` there.

A file with a mistake is skipped and the log says which field is wrong; the other landmarks and the world still load.

## Other structures and density
`spacing` and `separation` space copies of **the same** landmark. `minDistance` keeps different Steadings landmarks apart and does nothing between copies of one.

Separately, no two Steadings buildings are placed overlapping, copies of one landmark included. One underground and one on the surface may share the same spot, since they do not touch.

- Two different landmarks do not start closer than the larger of their `minDistance` values, measured in chunks as a square. `0` on both turns it off.
- When two could, one of them wins, picked from the world seed and the two positions. It does not matter which was explored first.
- The loser does not generate, even in the rare case where the winner itself then loses to a third, or is kept out by its own `exclusionZone`. A few spots stay empty.
- `minDistance` compares starting chunks. Overlap compares the ground each template covers, so large buildings take room on their own and need no larger number for that.
- It does not look at villages or other mods' structures.

The numbers add up. Each landmark has one possible spot in every `spacing` × `spacing` chunks (at `32`, one per 512 × 512 blocks, before biomes, terrain and `frequency`), so ten such landmarks are up to ten times as many buildings.

Very small `spacing` makes world generation slow, because each chunk checks the ground for every landmark and its neighbours. Measured with six landmarks on one machine:

| `spacing` | Generating a new area of 256 chunks |
| --- | --- |
| `8` | About 1.3 times as long as without landmarks; larger values cost less |
| `4` | About twice as long |
| `1` | About 7 times as long, enough to make a server's watchdog stop it. Do not use it with several landmarks. |

### Same seed, same places
With the same world seed, landmark files, templates, loot tables, installed mods and datapacks, the same places generate the same way, whatever order the world is explored in and however often the server restarts. Changing any of those, including adding one landmark, can change what generates in **new** chunks. A mod or datapack that replaces the terrain generator is only covered as far as its height and biome answers are themselves repeatable.

Minecraft's exclusion zone can keep a landmark away from **one** structure set:

```json
"exclusionZone": { "otherSet": "minecraft:villages", "chunkCount": 10 }
```

- No landmark starts within `chunkCount` chunks (1 to 16, in a square) of a spot where that set could start, even if nothing generated there.
- It compares starting chunks only, not the size of either building, and makes the landmark rarer.
- The set must come from Minecraft or from an installed mod, under that mod's id. Anything else, including other Steadings landmarks (use `minDistance`) and datapack-only sets, is ignored with a warning, because a missing set would stop the world from loading.

## Good to know
- A ship or dock on water needs `"allowWater": true` and `"terrainAdaptation": "none"`. The default, `beard_thin`, builds an island under it.
- A superflat world generates only the structure sets it lists, by default villages and strongholds, so no landmarks. Add `steadings:<id>` to `structure_overrides` to get them.
- The template's **north side is its front**: residents face that way, however the landmark is rotated.
- Changes to landmark files, templates and your loot tables need a restart or reopening the world. `/reload` does not apply them.
- A crash between two saves can lose or double a resident, as it can any entity.
- Chunks that already exist do not change. A removed or disabled landmark stays where it was built, but `/locate` no longer finds it.
- A structure block saves up to 48 blocks a side. Templates from other tools generate whole up to 240 blocks wide; wider ones can lose parts, and the log warns.
- A template is placed as it is. Jigsaw blocks in it become their "turns into" block; no further pieces are attached.
- Clients and servers both need Steadings installed. Only the server needs the config files.
- A landmark whose anchor was removed by a tool that bypasses normal block changes is noticed when its chunk next loads.
