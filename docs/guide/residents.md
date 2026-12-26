# Residents

How residents spawn, respawn and behave.

### Residents
```json
"residents": {
  "guard": { "entity": "minecraft:iron_golem", "respawnSeconds": 600 }
}
```

- Each position in `at` is one resident: two positions give two guards. A resident without a position never spawns.
- A resident keeps its normal behaviour unless you set otherwise (below), and never despawns. It arrives when the area around its position is first loaded.
- Without `respawnSeconds`, a dead resident is not replaced. With it (1 or more), a new one comes that long after the death, the next time the chunk of its position is loaded. The time is game time, so it does not run while the server is off.
- Only a death counts. Unloading, changing dimension or wandering off do not, and a resident that turns into something else (a villager struck by lightning) keeps its place.
- A resident that disappears without dying is not replaced: captured by an item, removed by another mod, or a hostile mob removed by Peaceful difficulty. Entities that cannot die, such as boats, are never replaced.
- Without `respawnSeconds`, a slot gets **one spawn attempt**. If the game or another mod refuses it, or the entity's mod is missing, the slot stays empty for good in that landmark, even after you fix the cause, and the log warns. With `respawnSeconds` the spawn is tried again after that long.
- A landmark keeps the residents it generated with: editing the file changes only landmarks generated afterwards.

## Positions
A position is `[x, y, z]`, counted in blocks from the building's lowest north-west corner as you saved it (the structure block's corner). It turns with the building.

- Give the block the resident stands **in**, usually the air above a floor.
- A position outside the building skips the whole landmark, and the log says which.
- With `variants`, each building has its own positions, in its own `at`, see [Variants](landmarks.md#variants).
- Structure block markers from 0.3.0 do nothing any more; the log names them.

### Resident settings
Everything here is optional. A resident without these fields behaves exactly like the same mob anywhere else.

| Field | Default | Meaning |
| --- | --- | --- |
| `entity` | required | Entity id, from Minecraft or any mod |
| `at` | none | Where it stands, a list such as `[[4, 1, 2]]`, see [Positions](#positions) |
| `nbt` | none | Extra entity data, see [Fields](landmarks.md#fields) |
| `respawnSeconds` | none | Seconds until a dead resident is replaced, `1` or more |
| `combat` | `native` | `native`, `passive` or `defensive` |
| `homeRadius` | none | How far from its position it likes to stay, `4` to `128` blocks |
| `protectFrom` | `[]` | Any of `hostile_mobs`, `players`, `environment` |
| `dropLoot` | `true` | `false`: dies without dropping items or experience |
| `facing` | `north` | Which way it looks when it appears, as you saved the building: `north` (the front), `east`, `south` or `west` |
| `homeSpeed` | `1.0` | Walking speed on the way home, `0.1` to `3`; used with `homeRadius` |
| `chaseRange` | `16` | Blocks an `attack` reaction chases at least, `1` to `128`; a mob that sees further keeps its own range |
| `flee` | `{"near": 16, "away": 16, "speed": 1.0}` | For a `flee` reaction: how near the player must be, how far it looks for a place (`1` to `128`) and how fast it goes (`0.1` to `3`, times the usual) |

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
