# Landmarks

Every setting of a landmark file and where landmarks generate.

## Fields

| Field | Default | Meaning |
| --- | --- | --- |
| `template` | one of the two | File in `config/steadings/templates/`, or an [installed template](#templates-from-installed-mods) id |
| `variants` | one of the two | Several templates with weights, see below |
| `biomes` | required | Biome ids and `#tags`. Missing ones are skipped and named in the log |
| `name` | the file's name | What messages call the landmark: 1 to 64 characters, without quotes, backslashes or formatting codes. See [Reactions](reactions.md#actions) |
| `enabled` | `true` | `false` stops it generating |
| `spacing` | `16` | How rare it is: the least distance between two copies, in chunks (1 to 2730) |
| `terrain` | `smooth` | `smooth` blends the ground to the building, `none` leaves it alone, `bury` covers it. `none` is the default on `water` |
| `placeOn` | `ground` | `ground`, `water` (docks and ships), `sea_floor`, or a height as a whole number |
| `yOffset` | `0` | Moves the landmark up or down. At `0` the template's bottom layer replaces the top block of the ground, see below. With a height in `placeOn` the bottom layer is at that height plus `yOffset`, minus 1 |
| `noMonsterSpawns` | off | No monster spawns by nature in the building or this many blocks around it, `0` to `128`, see [Keeping monsters away](#keeping-monsters-away) |
| `clear` | nothing | Blocks emptied around the building once placed: `{"above": 30, "below": 0, "sides": 4}`, see below |
| `rotation` | `random` | Which way the building's front (its north side as saved) faces: `random`, `north`, `east`, `south` or `west` |
| `step` | `surface_structures` | The world generation step it is built at, by Minecraft's name, such as `underground_structures` |
| `keepOut` | `["ores", "springs", "lakes"]` | What world generation may not put into the building, see [Keeping terrain features out](#keeping-terrain-features-out) |
| `keepOutMargin` | by kind | Blocks also kept clear around the building, `0` to `8` |
| `foundation` | natural | What goes into the gap under the building, see [The ground under a building](#the-ground-under-a-building) |
| `residents` | none | Slot name to `entity` and the optional resident settings, see [Residents](residents.md) |
| `loot` | none | Loot table and container positions by name, see [Loot](loot.md#loot) |
| `reactions` | none | What the landmark does about players, see [Reactions](reactions.md#reactions) |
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

### Keeping terrain features out
Minecraft places some things after buildings, which could replace their blocks. A landmark refuses the ones listed in `keepOut`:

| Name | What it stops | Kept clear around the building |
| --- | --- | --- |
| `ores` | Ores, and patches of dirt, gravel and stone such as granite and tuff | none |
| `springs` | Water and lava springs | 1 block |
| `lakes` | Water and lava lakes | 2 blocks |

- All are on by default. A name left out lets that thing generate as usual, and `[]` lets everything in.
- `keepOutMargin` replaces the distance above, for every name.
- It works when the world is generated. Places already generated are not repaired.
- What another mod places with its own code can still get in.

### Where it generates
A landmark is centred on its chunk. The ground is looked at in five places: under the middle and the four corners of the building, after rotation. It stands at the middle value of those five heights.

A spot Minecraft offers is left empty when:

- the biome under its middle is not in `biomes`;
- on `ground`, there is water or lava under the middle, or two or more corners are in an ocean that is not in `biomes`;
- on `ground` or `sea_floor`, the highest and lowest of the five differ by more than 24 blocks;
- the building would not fit between the bottom and the top of the world;
- another Steadings building would overlap it and has the better claim, see [Other structures and density](#other-structures-and-density).

On `ground`, a pond, a river or one corner in the ocean is allowed, and the ground is raised and filled under it. A bay or ravine between those five places goes unnoticed. Lakes are kept off the building, see [Keeping terrain features out](#keeping-terrain-features-out).

| `placeOn` | Stands on | Water under it | Uneven ground |
| --- | --- | --- | --- |
| `ground` | The top of the land | Small water allowed, the sea refused | Up to 24 blocks |
| `water` | The top of the water or land | Allowed | Allowed |
| `sea_floor` | The ground below any water | Allowed | Up to 24 blocks |
| a number | That height | Allowed | Allowed |

With `smooth`, the edges are shaped as Minecraft's `beard_thin` does it. On `ground` and `sea_floor`, the gap left under the building's solid blocks is then filled, see below. In the Nether the surfaces measure the roof, so give `placeOn` a height there.

### The ground under a building
`foundation` says what goes into the gap: `{"style": "natural", "depth": 24, "slope": 1, "blocks": []}`.

| Field | Default | Meaning |
| --- | --- | --- |
| `style` | `natural` | `natural`: three blocks of the ground's soil, dirt under grass, then the rock below it, sloping outward. `column`: one block all the way down. `none`: the gap stays. `island`: ground `depth` thick, thin at the edges, with air below it, as under a floating island |
| `depth` | `24` | The deepest gap that is filled, `0` to `64`. A deeper one stays open |
| `slope` | `1` | Blocks the ground drops for each block out from the walls, `0` to `4`. `0` adds no slope |
| `blocks` | none | Blocks to mix instead of the ground's own, such as `["minecraft:cobblestone", "minecraft:mossy_cobblestone"]` |

A block the game does not have is named in the log and left out.

- The slope starts at the blocks the building really stands on, and keeps off other structures.
- Further than 12 blocks from the walls, ground left floating under the floor is removed, as in the empty corner of a large L.
- It reaches 12 blocks out at most, as far as Minecraft lets a structure write. A drop deeper than 12 times `slope` still ends in a step.

### Clearing around a building
`clear` empties more than the template's own space, for a building dug into a hill.

| Field | Range | Empties |
| --- | --- | --- |
| `above` | `0` to `64` | Over the building, so that no hill hangs over it |
| `below` | `0` to `32` | Under the floor. The gaps under the building are then not filled |
| `sides` | `0` to `12` | Lowers the ground that far around the walls into an uneven slope, two blocks up for each block out, with grass and soil on top |

- Water, lava, the blocks holding them back and what stands under those are left. Another landmark keeps the ground under it and a ledge 3 blocks wide.
- Over the building only `above` blocks are emptied, while `sides` takes the hill down around it. Set `above` high enough for your hills, or the top can be left floating.
- With `"terrain": "none"`, `sides` may stop at the edge of the chunks the building stands in.

### Keeping monsters away
For a landmark that monsters keep overrunning, such as a school in a land full of beasts:

```json
"noMonsterSpawns": 48
```

- No monster spawns by nature inside the building, or within that many blocks of its walls, roof and floor. `0` covers the building only.
- A monster is a mob Minecraft counts as an enemy or spawns as a monster, from Minecraft or any mod. Animals, villagers and other mobs spawn as always, and so does everything farther away.
- Spawners, spawn eggs, commands, reactions and patrols are not stopped, and a monster can still walk in. To keep residents unharmed by those, add `"protectFrom": ["hostile_mobs"]`, see [Residents](residents.md#resident-settings).
- A destroyed landmark no longer keeps monsters away.
- It counts for landmarks generated after you write it. Ones already in the world keep spawning as before.

A file with a mistake is skipped and the log says which field is wrong; the other landmarks and the world still load.

## Other structures and density
`spacing` is the only setting that makes a landmark rarer, apart from where it is allowed: `biomes` and the ground.

- Each landmark gets one possible spot in every square of chunks one and a half times `spacing` wide. At `16` that is one per 384 × 384 blocks.
- Two copies are never closer than `spacing`, and are about one and a half times that apart on average.
- `spacing` says nothing about **other** landmarks. Four landmarks with `spacing` 1000 can still stand side by side.

No two Steadings buildings are placed overlapping, copies of one landmark included. One underground and one on the surface may share the same spot, since they do not touch.

- When two would overlap, one of them wins, picked from the world seed and the two positions. It does not matter which was explored first.
- The loser does not generate, even in the rare case where the winner itself then loses to a third. A few spots stay empty.
- Villages and other mods' structures are not looked at.

The numbers add up: ten landmarks give up to ten times as many buildings.

### When a building shows up too rarely
`spacing` sets how many spots are tried. How many of them accept the building depends on its `biomes`, on the land, and on its size: a larger building reaches more water and steeper ground.

1. Run `/steadings timing <landmark>` in a few places. It says how many of 64 spots would generate it, and why the others would not.
2. If spots are refused by biome, add `biomes`.
3. Otherwise, lower `spacing`. On one test world a 96×96 building at `13` was closer to find than a 9×9 one at `16`.
4. Keep `spacing` at about twice the building's width in chunks or more, so that its copies have room: `12` for a building 96 blocks wide.

Very small `spacing` makes world generation slow, because each chunk checks the ground for every landmark and its neighbours. Do not use `1` with several landmarks: it can be slow enough for a server's watchdog to stop it.

### Same seed, same places
With the same world seed, landmark files, templates, loot tables, installed mods and datapacks, the same places generate the same way, whatever order the world is explored in and however often the server restarts. Changing any of those, including adding one landmark, can change what generates in **new** chunks. A mod or datapack that replaces the terrain generator is only covered as far as its height and biome answers are themselves repeatable.

`clear` works on the blocks already there, so the edges of what it removes can differ with the order of exploring.

## Good to know
- A ship or dock on water needs `"placeOn": "water"`. Its `terrain` is then `none`, since `smooth` would raise an island under it.
- A superflat world generates only the structure sets it lists, by default villages and strongholds, so no landmarks. Add `steadings:<id>` to `structure_overrides` to get them.
- The template's **north side is its front**: residents face that way, however the landmark is rotated.
- Changes to landmark files, templates and your loot tables need a restart or reopening the world. `/reload` does not apply them.
- A crash between two saves can lose or double a resident, as it can any entity.
- Chunks that already exist do not change. A removed or disabled landmark stays where it was built, but `/locate` no longer finds it.
- A structure block saves up to 48 blocks a side. Templates from other tools generate whole up to 240 blocks wide; wider ones can lose parts, and the log warns.
- A template is placed as it is. Jigsaw blocks in it become their "turns into" block; no further pieces are attached.
- Clients and servers both need Steadings installed. Only the server needs the config files.
- A landmark whose anchor was removed by a tool that bypasses normal block changes is noticed when its chunk next loads.
