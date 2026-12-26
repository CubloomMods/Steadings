# Loot

How to fill a landmark's containers.

## Loot
The landmark file says **where the containers are** and **which loot table** they get. Minecraft's own loot tables do the rest.

**1. Note the container's position**, counted like a [resident's](residents.md#positions).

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
    "supplies": { "table": "steadings:camp/supplies", "at": [[2, 1, 3], [2, 1, 4]] },
    "treasure": { "table": "minecraft:chests/simple_dungeon", "at": [[8, 1, 11]] }
  }
}
```

**4. Test it.** Restart the server, or reopen the world, and read the log. In new land, run `/locate structure steadings:camp`, go there and open the chest.

Before opening it, `/data get block <x> <y> <z>` shows `LootTable`; afterwards it shows the items. `/loot give @s loot steadings:camp/supplies` tries a table without a landmark.

### How containers behave
- Chests, trapped chests, barrels, shulker boxes, dispensers, droppers and decorated pots can be given loot. A pot holds one stack.
- **Hoppers and crafters cannot**: a hopper would fill itself with nobody there and move the loot on, and a crafter broken before use would lose it. Containers from other mods work if they are ordinary Minecraft loot containers; only the iron chest of Iron Chests has been tested.
- Every position rolls on its own. Two chests listed under `supplies` each get the table.
- A **double chest** is two chests: list one half for one roll, both halves for two. An unlisted half keeps what you put in it.
- Anything you left in a listed container is replaced by the loot. Other containers are left as built.
- Chests renamed `steadings:<name>`, as in 0.3.0, do nothing any more; the log names them.
- The loot is rolled once, the first time the container is used or broken. It never refills.
- A variant gives loot only where its `at` places it, as with residents.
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
| The block at a loot position cannot take loot | A warning; the block is left as built |
| A `loot` entry has no position | A warning |

A table that only refers to a missing table inside it is not caught: Minecraft logs a warning and that entry gives nothing.
