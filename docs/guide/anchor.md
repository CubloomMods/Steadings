# Anchor

How a landmark is destroyed and what its anchor block can be.

## The anchor and destroying a landmark
Every generated landmark is remembered in the world's save. Removing its anchor, whether a player breaks it, an explosion takes it or a command replaces it, **destroys** the landmark for good:

- Steadings no longer reports it to mods that look for landmarks, such as a compass using the API below.
- Residents already there stay alive and keep their settings, and anything a reaction told them. Nobody respawns.
- The building stays. Nothing is removed, rebuilt or refilled, and placing a new anchor does not restore it.

Say where it goes with `at`, counted like a [resident's position](residents.md#positions):

```json
"anchor": { "at": [7, 0, 7] }
```

It **replaces** the block there, unless [`block` is `keep`](#keep-the-buildings-own-block), so hide it in a floor or show it off, as your pack needs.

- Choose a block **inside** the building. At its outer edge the terrain or later world generation can overwrite a plain anchor, and the landmark then counts as destroyed.
- Without a position the landmark works but cannot be destroyed.
- The position must be part of the saved template: air counts, a structure void does not.
- With `variants`, each building has its own, as `"at": { "anchor": [7, 0, 7] }`.
- An anchor block saved in the template is only decoration.

The anchor item does not drop by itself (give it a `drops` table that lists `steadings:anchor` if it should) and pistons cannot move it; you can make it another block altogether, see below.

Minecraft's `/locate` and compasses from other mods still find a destroyed landmark, because Steadings leaves the game's structure records alone. To find one that still stands, use:

```
/steadings locate watchtower
```

It answers like `/locate`, explored or not, and passes over destroyed landmarks; `steadings:watchtower` works too. Like `/locate`, it needs operator or cheat permission, and it cannot find a landmark you have since disabled or removed. With several destroyed ones close by it can take longer.

### What the anchor is
Name in `anchor` the block that should stand at the position instead of the plain anchor:

```json
"anchor": { "at": [7, 0, 7], "block": "minecraft:sand", "contact": { "top": "lava", "sides": "wither" } }
```

It **is** that block: it looks, sounds, falls, burns, grows and drops as it does, and the debug screen shows its name. Any block in one piece will do, from the game or a mod, including poppies, lanterns and glass. The landmark remembers the spot, and everything else you write changes only that about it.

| Field | Default | Meaning |
| --- | --- | --- |
| `block` | the plain anchor | The block that stands there, or `keep`. Block states such as `[axis=x]` turn with the building |
| `hardness` | the block's | How long it takes to mine. `-1` cannot be mined |
| `tool` | the block's | The tool that mines it fast: `pickaxe`, `axe`, `shovel`, `hoe` or `none`. With `pickaxe` it is slow by hand and drops nothing that way, as stone does |
| `blastResistance` | the block's | How well it stands up to explosions; `1200` is obsidian's |
| `drops` | the block's drops | A loot table id: what it drops instead, when mined or blown up |
| `light` | the block's | Light it gives off, `0` to `15` |
| `flammable` | as the block | `false` keeps fire and lava off it. `true` lets it burn away even if the block would not |
| `contact` | none | What each side does to a living thing that touches it, see [Sides that hurt](#sides-that-hurt) |
| `sink` | the block's shape | How deep one sinks into its top, in pixels: `0` to `16`. `16` falls right in |
| `quicksand` | `false` | `true`: one sinks through it as through powder snow |
| `soundsLike` | `block` | A block whose step and break sounds it has instead |
| `ambientSound` | none | A sound heard now and then by players nearby, on top of the block's own |
| `particle` | none | A particle seen now and then around it, such as `minecraft:end_rod`, on top of the block's own. Only particles without settings of their own |
| `ambienceRange` | `16` | How near, in blocks, a player must be for that sound and particle, `1` to `64` |
| `ambienceRate` | `1` | How often they happen compared with the usual, `0` to `10` |

- Everything is optional. With `at` and no `block`, the anchor is the plain one, and every field also works without `block`: `{"hardness": 30}` is just a tougher anchor.
- `{"block": "minecraft:magma_block", "quicksand": true}` is magma that swallows: one sinks through it, so nobody walks on it to be burned.
- `{"block": "minecraft:dirt", "hardness": 50, "tool": "axe", "blastResistance": 1200}` is dirt as tough as obsidian, mined quickly only with an axe and safe from explosions. Other hands still get through, very slowly.
- `quicksand` works like powder snow: whoever steps on it is caught and sinks slowly, climbs out slowly by holding jump, and falls through the bottom into whatever is below. With the eyes inside, one sees only the block, darkly.
- It catches a long fall, leather boots walk on it, mobs avoid it, and nobody suffocates or freezes in it. It takes the place of `sink`.
- A block that glows by itself, such as glowstone, still looks bright with `"light": 0`; it only lights nothing around it.
- A landmark's own settings are put on the block by changing the game's code at that one spot (mixins). A mod that rewrites the same things, such as a lighting engine, could interfere.

### Keep the building's own block
`"anchor": { "at": [7, 1, 7], "block": "keep" }` makes the block already there the anchor.

- It stays as built, with the way it faces and what it holds. Breaking it destroys the landmark.
- Your other anchor settings apply to it as to a named block.
- Air, liquids, structure and jigsaw blocks, and two-block things such as doors, beds and double chests cannot be kept. The landmark is skipped and the log says why.
- With an installed template that has several palettes, the block must be the same in all of them.
- If later world generation overwrites it, the same block is put back without what it held.

### Sides that hurt
`contact` says what each side does. A named side beats `sides` (the four walls), which beats `all`; a side nothing covers does nothing.

```json
"contact": {
  "top": "lava",
  "north": { "type": "fire", "damage": 2 },
  "sides": "wither"
}
```

| Type | Damage | What it does |
| --- | --- | --- |
| `prick` | `1` | As a cactus |
| `fire` | `1` | Also sets alight for 3 seconds |
| `lava` | `4` | Also sets alight for 15 seconds |
| `wither` | `1` | Also gives the wither effect for 3 seconds |
| `magma` | `1` | As a magma block: not while sneaking |
| `none` | `0` | Nothing. On `top`, it also stops a magma block burning |

- The sides are `top`, `bottom`, `north`, `south`, `east` and `west`, as the building is in its template; the four walls turn with the building.
- A `fire`, `lava` or `wither` side can set `"seconds"`, how long the burn or wither lasts (`0` to `60`; usually `3`, `15` and `3`).
- Write a type by itself, or `{"type": ..., "damage": ...}` with a damage up to `100`. A hit is followed by half a second of safety, as with any damage, so where two sides are touched the stronger counts.
- It hurts players, residents and other mobs alike, and mobs keep away from an anchor that hurts. A resident with `protectFrom: ["environment"]` is safe.
- Inside a flower, quicksand or anything else one can be in, every side counts.
- Anything written for `top` other than `magma` takes the place of a magma block's own burn.
- Nothing shows which side is which. Players find out.

### What destroys it
**Whatever removes the block destroys the landmark.** That includes more than a player's hand:

- fire and lava on a block that burns (set `"flammable": false` if they should not);
- water washing away a flower, or its floor being dug from under it;
- ice melting, and an enderman carrying off dirt or a flower;
- sand or gravel that falls and breaks, such as on a torch. If it lands whole, the landmark moves with it.
- Whoever removed its support is named. One that falls through a portal is destroyed too.

What a block becomes by itself or by a tool is still the anchor: grass turning to dirt, copper weathering, powder setting to concrete, a log being stripped. Pistons cannot move it. A block of bedrock or obsidian may leave players no way to destroy the landmark; the log warns, and `hardness` or `blastResistance` overrides it.

Blocks in two parts, such as doors, beds and tall flowers, cannot be used, and the plain anchor is kept.

The plain anchor drops nothing. A named block drops as usual, by its own tool rules, and `drops` replaces that with a loot table from Minecraft, a mod or your `loot_tables/` (see [Loot](loot.md#loot)); the plain anchor can be given one too. As with everything else, a landmark keeps the anchor it generated with.

Anchors placed by hand are plain.
