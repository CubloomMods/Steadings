# Loot

How to fill a landmark's containers.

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

**4. Test it.** Restart the server, or reopen the world, and read the log. In new land, run `/locate structure steadings:camp`, go there and open the chest.

Before opening it, `/data get block <x> <y> <z>` shows `LootTable`; afterwards it shows the items. `/loot give @s loot steadings:camp/supplies` tries a table without a landmark.

### How containers behave
- Chests, trapped chests, barrels, shulker boxes, dispensers, droppers and decorated pots can be marked. A pot holds one stack.
- **Hoppers and crafters cannot**: a hopper would fill itself with nobody there and move the loot on, and a crafter broken before use would lose it. Containers from other mods work if they are ordinary Minecraft loot containers and keep their names; only the iron chest of Iron Chests has been tested.
- Every marked container rolls on its own. Two chests both named `steadings:supplies` each get the table.
- A **double chest** is two chests: name one half for one roll, both halves for two. An unnamed half keeps what you put in it.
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
