# Steadings

![A stone church with a tall spire in a snowy forest at golden hour](docs/images/church.jpg)

Inhabited **landmarks** for Minecraft 1.21.1 (NeoForge) and 1.20.1 (Forge), made for modpack creators. You bring a structure template and a small JSON file; Steadings makes it generate in the world, puts your residents in it (any entity from any mod) and fills its chests from your loot tables. No Java, no datapack and no rebuilding.

The mod depends only on its loader. Take the jar for your version: `steadings-neoforge-1.21.1` needs NeoForge 21.1.268 or newer 21.1, `steadings-forge-1.20.1` needs Forge 47.4 or newer.

Steadings generates **nothing** until you configure a landmark.

## What a landmark can be

**On land or on water.** A church in the snow, or a ship riding the open sea.

![A wooden ship with white sails on calm water](docs/images/ship.jpg)

**Lived in.** Residents spawn where you place them, stay close to home and can come back after they die.

![A captain and two sailors on the deck of the ship](docs/images/crew.jpg)

![A priest and an iron golem inside the church](docs/images/inside.jpg)

**It answers back.** Hit the captain and the landmark can speak, call help and remember you. It can also have a name and [tell the whole server](docs/guide/reactions.md#announcing-to-the-server) who destroyed it.

![The captain shouting about mutiny while a vindicator arrives](docs/images/reaction.jpg)

The buildings in these pictures are **not part of Steadings**. Church from [GYREE Structures](https://modrinth.com/datapack/gye-structures) by gye20 ([CC BY 4.0](https://creativecommons.org/licenses/by/4.0/)), ship from [Ships](https://modrinth.com/mod/ships) by EMD123 (Apache-2.0). Residents, loot and anchor were added for the pictures, which use the Complementary Reimagined shaders.

## Make a landmark
Build in the Minecraft version you play: 1.20.1 cannot read a building saved in 1.21.1. See [Versions](docs/guide/versions.md).

1. Build it in game and save it with a structure block. Note where each resident should stand, counted in blocks from the structure's lowest north-west corner.

   Give the **anchor** a position where players must dig or blow up to destroy the landmark, see [Anchor](docs/guide/anchor.md). To give a chest loot, list its position, see [Loot](docs/guide/loot.md#loot).
2. Copy the saved file from `<world>/generated/<namespace>/structures/` to `config/steadings/templates/`.

   To use a building another mod ships instead, name its id, see [Templates from installed mods](docs/guide/landmarks.md#templates-from-installed-mods).
3. Add `config/steadings/landmarks/<id>.json`. The structure is called `steadings:<id>`.

   Template paths use lower case letters, digits, `_`, `-`, `.` and `/`.
4. Restart the server, or reopen the world.

```json
{
  "template": "watchtower.nbt",
  "biomes": ["#minecraft:is_forest", "minecraft:plains"],
  "spacing": 16,
  "residents": {
    "trainer": { "entity": "minecraft:villager", "nbt": "{CustomName:'\"Trainer\"'}", "at": [[4, 1, 2]] }
  }
}
```

The first start creates the `config/steadings/` folders. To check your files, run `/steadings validate`, then create a new world (or travel somewhere new) and run `/steadings locate watchtower`. The log names every file it skipped and why.

Steadings generates no structure of its own. To try it without building one, copy the [example](docs/guide/example.md), whose landmark is called `outpost`.

## Guide

| You want to | Read |
| --- | --- |
| Every setting of a landmark file and where landmarks generate | [Landmarks](docs/guide/landmarks.md) |
| How residents spawn, respawn and behave | [Residents](docs/guide/residents.md) |
| How to fill a landmark's containers | [Loot](docs/guide/loot.md) |
| How a landmark is destroyed and what its anchor block can be | [Anchor](docs/guide/anchor.md) |
| What a landmark does when players act | [Reactions](docs/guide/reactions.md) |
| Why a landmark is wrong or missing | [Commands](docs/guide/commands.md) |
| Try a finished landmark | [Example](docs/guide/example.md) |
| What differs between 1.20.1 and 1.21.1 | [Versions](docs/guide/versions.md) |
| How another mod asks Steadings about landmarks | [For mod developers](docs/guide/api.md) |

## For developers
`./gradlew build` builds and tests the mod for both versions, with Java 21 and 17 installed. See [Development](docs/development.md) for running and releasing.
