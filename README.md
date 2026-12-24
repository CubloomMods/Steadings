# Steadings

Inhabited **landmarks** for Minecraft 1.21.1 (NeoForge), made for modpack creators. You bring a structure template and a small JSON file; Steadings makes it generate in the world, puts your residents in it (any entity from any mod) and fills its chests from your loot tables. No Java, no datapack and no rebuilding. The mod depends only on NeoForge.

Steadings generates **nothing** until you configure a landmark.

## Make a landmark
1. Build it in game and save it with a structure block. Where a resident should stand, put another structure block in **DATA** mode with the metadata `steadings:<slot>`, for example `steadings:trainer`. Place one **Landmark Anchor** (`/give @s steadings:anchor`) where players must dig or blow up to destroy the landmark, see below. To give a chest loot, rename it, see [Loot](#loot).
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

The first start creates the `config/steadings/` folders. Steadings ships no structure of its own: every landmark is one you make.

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
| `loot` | none | Container name to loot table id, see [Loot](#loot) |
| `reactions` | none | What the landmark does about players, see [Reactions](#reactions) |
| `exclusionZone` | none | Keep away from one other structure set, see below |
| `anchor` | none | How the anchor looks and behaves, see [Disguising the anchor](#disguising-the-anchor) |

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

## Loot
The template says **which container**, the landmark file says **which loot table**. Minecraft's own loot tables do the rest.

**1. Mark a chest.** Rename it `steadings:<name>` in an anvil before placing it, or take one already named:

```
/give @s minecraft:chest[minecraft:custom_name='"steadings:supplies"']
```

Place it in your build and save the template with the structure block as usual. `<name>` uses lower case letters, digits and `_`. The name is removed when the landmark generates, so players see an ordinary chest.

**2. Write a loot table**, or skip this and use one from Minecraft or a mod. `config/steadings/loot_tables/camp/supplies.json` is the table `steadings:camp/supplies`, in [Minecraft's format](https://minecraft.wiki/w/Loot_table):

```json
{
  "type": "minecraft:chest",
  "pools": [
    {
      "rolls": { "type": "minecraft:uniform", "min": 3, "max": 6 },
      "entries": [
        { "type": "minecraft:item", "name": "minecraft:bread", "weight": 5,
          "functions": [{ "function": "minecraft:set_count", "count": { "type": "minecraft:uniform", "min": 1, "max": 4 } }] },
        { "type": "minecraft:item", "name": "minecraft:emerald", "weight": 1 }
      ]
    }
  ]
}
```

**3. Name it in the landmark file**, `config/steadings/landmarks/camp.json`:

```json
{
  "template": "camp.nbt",
  "biomes": ["minecraft:plains"],
  "loot": {
    "supplies": "steadings:camp/supplies",
    "treasure": "minecraft:chests/simple_dungeon"
  }
}
```

**4. Test it.** Restart the server, or reopen the world, and read the log. In new land, run `/locate structure steadings:camp`, go there and open the chest. Before opening it, `/data get block <x> <y> <z>` shows `LootTable`; afterwards it shows the items. `/loot give @s loot steadings:camp/supplies` tries a table without a landmark.

### How containers behave
- Chests, trapped chests, barrels, shulker boxes, dispensers, droppers and decorated pots can be marked. A pot holds one stack.
- **Hoppers and crafters cannot**: a hopper would fill itself with nobody there and move the loot on, and a crafter broken before use would lose it. Containers from other mods work if they are ordinary Minecraft loot containers and keep their names; none has been tested.
- Every marked container rolls on its own. Two chests both named `steadings:supplies` each get the table. A **double chest** is two chests: name one half for one roll, both halves for two. An unnamed half keeps what you put in it.
- Anything you left in a marked container is replaced by the loot. Unmarked containers are left as built.
- The loot is rolled once, the first time the container is used or broken. It never refills.
- A variant gives loot only where it has that container, as with residents.
- A landmark keeps the table **names** it generated with. A table's **contents** are read when the container is first used, so editing your file changes unopened chests too, and deleting it leaves them empty.

### When something is wrong
A mistake in your own files stops that landmark from generating; something another mod might provide does not. Other landmarks load as usual, and the log says why.

| Problem | Result |
| --- | --- |
| `loot` is malformed | The landmark is skipped |
| `anchor.drops` names a `steadings:` table that has no usable file | As for `loot`: skipped, or does not generate |
| A `steadings:` table has no file, or the file is not one JSON object | The landmark is skipped |
| Minecraft rejects your table (an unknown item, a bad function) or its conditions switch it off | The landmark does not generate |
| A table of Minecraft or another mod does not exist | A warning; the landmark generates and the container is empty |
| A marked container has no `loot` entry, or the block cannot take loot | A warning; the block is left as built |
| `loot` names a container no template has | A warning |

A table that only refers to a missing table inside it is not caught: Minecraft logs a warning and that entry gives nothing.

## The anchor and destroying a landmark
Every generated landmark is remembered in the world's save. Removing its anchor, whether a player breaks it, an explosion takes it or a command replaces it, **destroys** the landmark for good:

- Steadings no longer reports it to mods that look for landmarks, such as a compass using the API below.
- Residents already there stay alive and keep their settings, and anything a reaction told them. Nobody respawns.
- The building stays. Nothing is removed, rebuilt or refilled, and placing a new anchor does not restore it.

Use at most one anchor per template; a template with more is skipped. Without one the landmark works but cannot be destroyed. Hide the anchor or show it off, as your pack needs. The anchor itself never drops and pistons cannot move it; a disguised one can drop something else, see below.

Minecraft's `/locate` and compasses from other mods still find a destroyed landmark, because Steadings leaves the game's structure records alone. To find one that still stands, use:

```
/steadings locate watchtower
```

It answers like `/locate`, explored or not, and passes over destroyed landmarks; `steadings:watchtower` works too. Like `/locate`, it needs operator or cheat permission, and it cannot find a landmark you have since disabled or removed. With several destroyed ones close by it can take longer.

### Disguising the anchor
An anchor can pass for any block. Put the plain anchor in your template as usual and add `anchor` to the landmark file:

```json
"anchor": {
  "block": "minecraft:oak_log[axis=x]",
  "ambientSound": "minecraft:block.beacon.ambient",
  "particle": "minecraft:end_rod"
}
```

| Field | Default | Meaning |
| --- | --- | --- |
| `block` | the anchor's own look | The block it looks and sounds like. Block states such as `[axis=x]` turn with the building |
| `hardness` | `block`'s, else `5` | How long it takes to mine. `-1` cannot be mined |
| `blastResistance` | `block`'s, else `6` | How well it stands up to explosions |
| `tool` | `block`'s | The tool that mines it fast: `pickaxe`, `axe`, `shovel`, `hoe` or `none`. With `pickaxe` it is slow by hand, as stone is |
| `light` | `block`'s | Light it gives off, `0` to `15` |
| `contactDamage` | none | Damage (up to `100`) to a living thing standing on or against it, twice a second at most |
| `sink` | as `block`'s shape | How deep one sinks into its top, in pixels: `0` to `16`. `16` falls right in. Soul sand and mud sink `2` |
| `soundsLike` | `block` | A block whose step and break sounds it has instead |
| `real` | `false` | `true`: the anchor is `block` itself, not a copy, see [Real blocks](#real-blocks-trial) |
| `contactType` | `prick` | How `contactDamage` hurts: `prick` (as a cactus), `fire` or `wither` |
| `drops` | `block`'s drops | A loot table id: what it drops instead |
| `flammable` | as `block` | `false` keeps fire off it. `true` lets it burn even if `block` would not, as planks do |
| `quicksand` | `false` | `true`: one sinks through it as through powder snow, see below |
| `ambientSound` | none | A sound heard now and then by players nearby |
| `particle` | none | A particle seen now and then around it, such as `minecraft:end_rod`. Only particles without settings of their own |

- Everything is optional. A landmark without `anchor` has the plain anchor, and every field also works without `block`: `{"hardness": 30}` is just a tougher anchor.
- `contactDamage` hurts players, residents and other mobs alike, as a cactus does, armour included. A resident with `protectFrom: ["environment"]` is safe. To be touchable from the side, its collision box is one pixel smaller than it looks.
- What `block` gives also includes how slippery it is, how it glows (a magma block stays bright in the dark) and its own particles and noises, such as the drips of crying obsidian. Writing `particle` or `ambientSound` replaces those particles and noises.
- Some of what Minecraft's blocks do comes along: a magma disguise burns what walks on it (not while sneaking; `contactDamage` replaces the burn and `0` turns it off), a hay bale softens falls, mobs keep away from what hurts, and the plants of dirt, grass, sand and the like can be planted on it. A block from a mod gives its looks and values only. The disguise also changes as its block would: a grass or mycelium disguise dies to dirt when covered and spreads to dirt around it, dirt beside grass grows over, nylium turns to netherrack when covered, redstone ore lights up when touched, copper oxidises, sand, red sand and gravel fall when nothing holds them up, and concrete powder also sets in water. A falling anchor takes its landmark with it. Only the disguise changes, so none of this destroys the landmark. A soul sand disguise slows as soul sand does, but Soul Speed boots do not work on it. Magma's bubble columns and what tools do to a block (stripping, waxing, tilling) are not copied.
- An obsidian disguise is safe from TNT and a bedrock one cannot be mined, so players could not destroy that landmark. The log warns; `blastResistance` or `hardness` overrides it.
- `block` must be a full, solid block, so not glass, leaves, stairs or chests. One the game does not have, or cannot use, is named in the log and the anchor keeps its own look.
- It drops what `block` drops when broken or blown up, by the same tool rules: a stone disguise needs a pickaxe, an ore gives ore and experience, silk touch and fortune work. `tool` changes which tool that is. `drops` names a loot table instead, from Minecraft, a mod or your `loot_tables/` (see [Loot](#loot)), for example a dirt anchor that drops armour; it gives no experience, and the same tool rules apply. The anchor itself never drops, and one without `block` or `drops` drops nothing.
- Fire and lava treat it as `block`: a plank or wool disguise catches and burns away, **which destroys the landmark** (no player is named, and nothing drops). Set `"flammable": false` if fire should not be a way to destroy it. Netherrack's everlasting fire burns on a netherrack disguise.
- `quicksand` works like powder snow: whoever steps on it is caught and sinks slowly, climbs out slowly by holding jump, and falls through the bottom into whatever is below. With the eyes inside, one sees only the block, darkly. It catches a long fall without damage, leather boots walk on it, mobs avoid it, and nobody suffocates or freezes in it. It takes the place of `sink`. The anchor can still be mined and blown up.
- Its name stays **Landmark Anchor**: the debug screen (F3), and mods that show what you look at, give it away.
- As with everything else, a landmark keeps the disguise it generated with. Anchors placed by hand are plain.

### Real blocks (trial)
With `"real": true` the landmark places `block` itself where the anchor was, and remembers the spot. It is that block in every way, so it need not be a full one: a poppy, a lantern or glass work too. Removing it, however that happens, destroys the landmark.

```json
"anchor": { "block": "minecraft:sand", "real": true, "contactDamage": 1, "contactType": "wither" }
```

- Every setting in the table above can be added to a real block. What you write changes only that; the rest stays the block's own. `particle` and `ambientSound` are added to the block's own particles and noises, and `drops` applies when it is mined, not when it is blown up.
- `quicksand`, `sink`, `light`, `flammable`, `hardness`, `tool`, `blastResistance` and `soundsLike` work by changing the game's own code (mixins) at the anchor's position. A mod that rewrites the same things, such as a lighting engine, could interfere.
- `{"block": "minecraft:magma_block", "real": true, "quicksand": true, "contactDamage": 0}` is magma that swallows and does not burn. A block that glows by itself, such as glowstone, still looks bright with `"light": 0`; it only lights nothing around it.
- `{"block": "minecraft:dirt", "real": true, "hardness": 50, "tool": "axe", "blastResistance": 1200}` is dirt as tough as obsidian, mined quickly only with an axe and safe from explosions. Other hands still get through, very slowly.
- What the block does by itself stays allowed: grass turning to dirt, copper weathering, powder setting to concrete, a log being stripped. Sand and gravel fall and take the landmark along; landing somewhere they break, such as on a torch, destroys it, and whoever removed their support is named.
- Whatever removes the block destroys the landmark, so a flower can be lost to water or to its floor being dug away, and an enderman can carry off dirt or a flower. Ice that melts counts as removed. Pistons cannot move it.
- Blocks in two parts, such as doors, beds and tall flowers, cannot be used.

## Reactions
A landmark can answer what players do to it. Everything is optional: without `reactions` it behaves as above.

```json
{
  "template": "camp.nbt",
  "biomes": ["minecraft:plains"],
  "residents": {
    "guard": { "entity": "minecraft:iron_golem", "homeRadius": 24 },
    "villager": { "entity": "minecraft:villager" }
  },
  "reactions": {
    "attacked": [
      { "if": { "destroyed": false }, "cooldownSeconds": 30, "then": [
        { "do": "say", "speaker": "guard", "text": "To arms!" },
        { "do": "attack", "who": "guard", "seconds": 60 },
        { "do": "spawn", "entity": "minecraft:pillager", "count": 2, "maxAlive": 4, "attack": true }
      ]}
    ],
    "destroyed": [
      { "then": [
        { "do": "favor", "amount": -50 },
        { "do": "attack", "who": "guard", "permanent": true, "ignoreHome": true },
        { "do": "flee", "who": "villager", "seconds": 120 }
      ]}
    ]
  }
}
```

### Events and rules
`reactions` has up to three lists of rules, at most 16 in each.

| Event | When |
| --- | --- |
| `attacked` | A player takes health from a resident. Every damaging hit |
| `died` | A resident dies, from any cause |
| `destroyed` | The anchor is removed. Once for each landmark |

`attacked` and `died` keep firing after the landmark is destroyed.

| Rule field | Default | Meaning |
| --- | --- | --- |
| `then` | required | 1 to 8 actions, run in order |
| `of` | any | Slot name or list: whose resident it happened to. Not for `destroyed` |
| `if` | always | `{"standing": {"atLeast": n, "atMost": n}, "destroyed": true or false}`, all must hold. `destroyed` is not for `destroyed` rules |
| `once` | repeats | `"player"`: once for each player. `"landmark"`: once altogether |
| `cooldownSeconds` | `10` for `attacked`, `60` with `spawn`, else `0` | Least time between two firings |
| `cooldownPer` | `"player"` | `"player"` or `"landmark"`. A rule that spawns is always per landmark |
| `repeatable` | `false` | Says that a command is meant to run again and again |

All rules of an event see the standing as it was **before** that event, then run in the order written.

### Standing
Each landmark keeps a number for each player, `0` at first, from `-100` to `100`. Only `favor` changes it. It is saved, outlives the landmark's destruction and is not shown to players. There is no reputation shared between landmarks.

A trader who has had enough, on the third hit:
```json
"attacked": [
  { "of": "trader", "cooldownSeconds": 0, "then": [ { "do": "favor", "amount": -10 } ] },
  { "of": "trader", "if": { "standing": { "atMost": -20 } }, "once": "player", "then": [
    { "do": "say", "speaker": "trader", "text": "We are done here." },
    { "do": "leave", "who": "self" }
  ]}
]
```
Without `"cooldownSeconds": 0`, hits within 10 seconds of the last would not count.

### Actions
`who` is a slot name, a list, `"*"` for every resident, or `"self"` for the one the event happened to.

| Action | Fields | What it does |
| --- | --- | --- |
| `say` | `text` (to 256), `speaker` | A chat line to the responsible player; `{player}` is their name. With `speaker`, a slot name, it is said by that resident, and only while one is alive and loaded |
| `favor` | `amount` (-200 to 200) | Changes the player's standing |
| `attack` | `who`, `seconds` (60) or `permanent`, `ignoreHome` | Residents go after the player |
| `flee` | `who`, `seconds` (60) or `permanent` | Residents keep away from the player |
| `leave` | `who` | Residents go for good |
| `spawn` | `entity`, `nbt`, `count` (1, to 8), `maxAlive` (= `count`, to 16), `at`, `attack` | Brings reinforcements |
| `command` | `command` | Runs a server command |

**The player.** Events name a player only when one is certainly responsible: the hit or killing blow was theirs, or they removed the anchor by hand or with their explosion. A kill by their wolf or golem, or an anchor removed by a command, names nobody. Then actions that need a player are skipped, rules with a `standing` condition or `"once": "player"` do not fire, and the rest still happens.

**`attack` and `flee`** steer the mob's own AI and add nothing to it.
- A mob that cannot attack, such as a villager or cow, does not start to. One that cannot walk, such as a slime or ghast, cannot flee. Wardens and modded mobs with their own AI may not follow. `NoAI` mobs do neither.
- The newest of the two wins for a resident and player. It is kept by the slot, so it survives restarts, reloading and conversion, and a replacement resident remembers. It starts working whenever the resident and player are both loaded and near.
- An attacker must have the player within its follow range (at least 16 blocks). Creative and spectator players, and Peaceful, are respected.
- It overrides `combat` (`passive`, `defensive`) for that player only. A resident fleeing someone does not target them.
- Fleeing happens while the player is within 16 blocks. A resident with `homeRadius` picks places within it.
- `homeRadius` still limits a chase. `"ignoreHome": true`, only with `"permanent": true`, lifts it while that player is being chased.
- **A permanent grudge cannot be undone.**

**`leave`** removes the resident in a puff of smoke and closes its slot **for good**, even with `respawnSeconds`. It is no death: no drops, experience or event, and **whatever it carried or wore is lost**. A lead drops and a villager frees its bed and job. An unloaded resident goes when next loaded. On a dead resident waiting to respawn, it cancels the respawn.

**`spawn`**
- They appear near the marker of the slot `at`, else of the event's resident, else the landmark's anchor or middle, on solid ground with free room. Without room, or with that place unloaded, nothing comes. Nothing is loaded for them, so this does not suit flying or water mobs in open air or water.
- At most `maxAlive` of one action and 32 of one landmark are alive. Death or removal frees a place; unloading does not. This is saved.
- They are not residents: hurting them raises no events. They despawn as that mob normally would. `"attack": true` sends them after the player for as long as they live.
- They drop their normal loot, so a generous rule can be farmed. Keep `maxAlive` low and the cooldown long.

### Commands
**Reaction commands are trusted server configuration.** Anyone who can edit the landmark files, or who made the world you load, decides what they run.
- They run at permission level **2**, like a command block, in the landmark's dimension at its anchor. The player's own permissions are never used.
- The sender is the server, with no entity, so **`@s` matches nobody** and `@p` means whoever is nearest the landmark. Use `{player}`.
- Placeholders: `{player}`, `{uuid}`, `{x}`, `{y}`, `{z}`, `{dimension}`. A rule with a command naming the player does not fire at all unless that player is known, and for `{player}`, online with an ordinary Minecraft name.
- A command that fails is logged and not tried again, and its `once` stays used.
- On `attacked` and `died`, a rule with a command **must** say `once` or `"repeatable": true`, so that a reward cannot be farmed by accident. Positive `favor` without `once` is warned about for the same reason.

### What is guaranteed
- A landmark keeps the reactions it generated with. Editing the file changes only new landmarks.
- Before anything with `once`, `command`, `spawn` or `leave` happens, the landmark's state is written to disk. If that fails, nothing happens and nothing is used up.
- A saved `once` is not given again. It can be **lost**: after a crash, or when a command fails or a spawn is refused. This is not a transaction with inventories or the world.
- A mistake in `reactions`, including a misspelt field, skips the whole landmark and the log says why.
- Commands or damage caused by a reaction can set off reactions once more, but those set off nothing further. Delayed causes, such as `/schedule`, are not followed.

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
With the same world seed, landmark files, templates, loot tables, installed mods and datapacks, the same places generate the same way, whatever order the world is explored in and however often the server restarts. Changing any of those, including adding one landmark, can change what generates in **new** chunks. A mod or datapack that replaces the terrain generator is only covered as far as its height and biome answers are themselves repeatable.

Minecraft's exclusion zone can keep a landmark away from **one** structure set:

```json
"exclusionZone": { "otherSet": "minecraft:villages", "chunkCount": 10 }
```

- No landmark starts within `chunkCount` chunks (1 to 16, in a square) of a spot where that set could start, even if nothing generated there.
- It compares starting chunks only, not the size of either building, and makes the landmark rarer.
- The set must come from Minecraft or from an installed mod, under that mod's id. Anything else, including other Steadings landmarks (use `minDistance`) and datapack-only sets, is ignored with a warning, because a missing set would stop the world from loading.

## Good to know
- The template's **north side is its front**: residents face that way, however the landmark is rotated.
- Changes to landmark files, templates and your loot tables need a restart or reopening the world. `/reload` does not apply them.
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
