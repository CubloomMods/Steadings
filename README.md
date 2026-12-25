# Steadings

Inhabited **landmarks** for Minecraft 1.21.1 (NeoForge), made for modpack creators. You bring a structure template and a small JSON file; Steadings makes it generate in the world, puts your residents in it (any entity from any mod) and fills its chests from your loot tables. No Java, no datapack and no rebuilding.

The mod depends only on NeoForge.

Steadings generates **nothing** until you configure a landmark.

## Make a landmark
1. Build it in game and save it with a structure block. Where a resident should stand, put another structure block in **DATA** mode with the metadata `steadings:<slot>`, for example `steadings:trainer`.

   Place one **Landmark Anchor** (`/give @s steadings:anchor`) where players must dig or blow up to destroy the landmark, see [Anchor](docs/guide/anchor.md). To give a chest loot, rename it, see [Loot](docs/guide/loot.md#loot).
2. Copy the saved file from `<world>/generated/<namespace>/structures/` to `config/steadings/templates/`.
3. Add `config/steadings/landmarks/<id>.json`. The structure is called `steadings:<id>`.

   Template paths use lower case letters, digits, `_`, `-`, `.` and `/`.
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
| How another mod asks Steadings about landmarks | [For mod developers](docs/guide/api.md) |

## For developers
`./gradlew build` builds and tests the mod. See [Development](docs/development.md) for running and releasing.
