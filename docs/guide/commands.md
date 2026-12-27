# Commands

Commands for checking your landmarks in game. All need permission level 2 (operator, or a world with cheats).

| Command | What it answers |
| --- | --- |
| `/steadings validate` | What is wrong with the files in `config/steadings/`, as they are now. |
| `/steadings list` | Which landmarks this world loaded, and how many of each are standing or destroyed. |
| `/steadings info` | The nearest known landmark: position, template, your standing and every resident slot. |
| `/steadings check <landmark>` | The template the chunk you are in would get, and why it would or would not generate there. |
| `/steadings locate <landmark>` | Where the nearest landmark that has not been destroyed is. |

- Nothing is placed or changed. `locate` also saves its result as [command data](#reading-what-locate-found).
- `list` and `info` know only landmarks in the current dimension that have been generated and loaded.

## Reading what locate found
Each `/steadings locate` overwrites the command storage `steadings:locate`, for datapacks and other mods.

```
/data get storage steadings:locate
{found: 1b, landmark: "steadings:church", dimension: "minecraft:overworld", x: 1234, z: -560}
```

| Key | Holds |
| --- | --- |
| `found` | `1b` when a landmark was found, `0b` otherwise. |
| `landmark` | The landmark's id. |
| `dimension` | The dimension searched. |
| `x`, `z` | The position the chat answer gives. There is no height. |

- A search that finds nothing, or names no landmark, leaves only `{found: 0b}`.
- There is one result for the whole server, so read it right after running the command.
- A command Minecraft rejects, for its syntax or a missing permission, leaves the earlier result. Check that it succeeded:

```
execute store success score <holder> <objective> run steadings locate church
```

## After editing a file
1. Run `/steadings validate`.
2. Fix what it names. At most 20 problems are shown in chat; the log has them all.
3. Reopen the world or restart the server. `/reload` changes nothing.

Its first line counts the landmarks that can load, the files skipped and all the messages. A message without "landmark skipped" is a warning: that landmark still loads.

## Without joining a world
A dedicated server started with `-Dsteadings.validate=true` validates the files and exits before loading any world. The exit status is `1` when a landmark is skipped or switched off or a folder cannot be read, and `0` otherwise.

- Add the flag to the server's `user_jvm_args.txt` for one start, then remove it.
- In this repository, `./gradlew validateLandmarks` does it for `run/config/steadings` with the mods in `run/mods`. `-PlandmarkConfig=<folder>` checks another folder, which must hold a `landmarks/` folder.
- It takes as long as the server takes to load its mods.

`validate` also names biomes and entities that the world does not have. Loot tables from other mods are only checked when the world opens, so read the log for those.

## When a landmark does not show up
Stand where you expected it and run `/steadings check <landmark>`. It answers two things:

- **Spacing:** whether this chunk is one the landmark is tried in (`spacing`, `frequency`, `exclusionZone`).
- **Ground:** the first rule that keeps it out: biome, water, terrain, world height or `minDistance`.

To see one in a new place, use `/steadings locate`. Minecraft's `/place structure` builds the template but does not make it a landmark: it has no residents and is not tracked.

## Find a position
Walk into a generated landmark, look at a block and run:

```
/steadings position
```

It answers with the block's position in the building, such as `[6, 1, 9]`, ready for `at`. Click the line to copy it. `/steadings position <x> <y> <z>` asks about any loaded block, also from the console.

For another mod's building: add a landmark with just the template, find it with `/steadings locate`, walk through it and collect the positions.
