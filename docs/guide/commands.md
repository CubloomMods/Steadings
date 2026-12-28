# Commands

Commands for checking your landmarks in game. All need permission level 2 (operator, or a world with cheats).

| Command | What it answers |
| --- | --- |
| `/steadings validate` | What is wrong with the files in `config/steadings/`, as they are now. |
| `/steadings list` | Which landmarks this world loaded, and how many of each are standing or destroyed. |
| `/steadings info` | The nearest known landmark: position, template, your standing and every resident slot. |
| `/steadings check <landmark>` | The template the chunk you are in would get, and why it would or would not generate there. |
| `/steadings timing <landmark>` | How long 64 possible spots around you take to check, how many suit and why the rest are refused. The server waits for it. |
| `/steadings locate <landmark>` | Where the nearest landmark that has not been destroyed is. |

- Nothing is placed or changed. `locate` also saves its result as [command data](#reading-what-locate-found).
- `list` and `info` know only landmarks in the current dimension that have been generated and loaded.

## How locate searches

Run by a player, `locate` returns at once and searches in the time each server tick has left. The answer comes in chat when it is found.

- A command run with its output hidden, as in a function or by another mod, stores the result and says nothing.
- With the game rule `sendCommandFeedback` off, a found landmark is only stored, as with `/locate`.

- A player has one search: a new one replaces it, and leaving ends it.
- Several players' searches take turns.
- A search reaches 10000 blocks, and never further than `/locate`. Set `locateRadius` in `config/steadings-server.toml` to change it.
- Searches take at most 25 ms of each tick. `locateTickMillis` in the same file changes it: more finishes sooner and can lag the server.
- From the console or a command block it searches all at once, as far as `/locate`, and the server waits for it.

## Reading what locate found

Each `/steadings locate` writes the command storage `steadings:locate`, for datapacks and other mods. A player's result is under their UUID:

```
/data get storage steadings:locate
{"380df991-f603-344c-a090-369bad2a924a": {found: 1b, landmark: "steadings:church", dimension: "minecraft:overworld", x: 1234, z: -560}}
```

| Key | Holds |
| --- | --- |
| `pending` | `1b` while the search runs, with no other key. |
| `found` | `1b` when a landmark was found, `0b` otherwise. |
| `landmark` | The landmark's id. |
| `dimension` | The dimension searched. |
| `x`, `z` | The position the chat answer gives. There is no height. |

- A search that finds nothing, names no landmark or is cut short leaves only `{found: 0b}`.
- A run without a player writes these keys at the top level, not under a UUID, and keeps the players' entries.
- A command Minecraft rejects, for its syntax or a missing permission, leaves the earlier result. Check that it succeeded:

```
execute store success score <holder> <objective> run steadings locate church
```

- A player's run returns `1`, not the distance. Success means the search started.

## After editing a file
1. Run `/steadings validate`.
2. Fix what it names. At most 20 problems are shown in chat; the log has them all.
3. Reopen the world or restart the server. `/reload` changes nothing.

Its first line counts the landmarks that can load, the files skipped and all the messages. A message without "landmark skipped" is a warning: that landmark still loads.

## Without joining a world
A dedicated server started with `-Dsteadings.validate=true` validates the files and exits before loading any world. The exit status is `1` when a landmark is skipped or switched off or a folder cannot be read, and `0` otherwise.

- Add the flag to the server's `user_jvm_args.txt` for one start, then remove it.
- In this repository, `./gradlew validateLandmarks` does it for `run/config/steadings` on both versions.
- One version alone is `./gradlew :forge-1.20.1:validateLandmarks`. It uses the mods in `run-forge/mods`, NeoForge those in `run/mods`.
- `-PlandmarkConfig=<folder>` checks another folder, which must hold a `landmarks/` folder.
- It takes as long as the server takes to load its mods.

`validate` also names biomes and entities that the world does not have. Loot tables from other mods are only checked when the world opens, so read the log for those.

## When a landmark does not show up
Stand where you expected it and run `/steadings check <landmark>`. It answers two things:

- **Spacing:** whether this chunk is one the landmark is tried in (`spacing`).
- **Ground:** the first rule that keeps it out: biome, water, uneven ground, world height or an overlapping building.

To see one in a new place, use `/steadings locate`. Minecraft's `/place structure` builds the template but does not make it a landmark: it has no residents and is not tracked.

## Find a position
Walk into a generated landmark, look at a block and run:

```
/steadings position
```

It answers with the block's position in the building, such as `[6, 1, 9]`, ready for `at`. Click the line to copy it. `/steadings position <x> <y> <z>` asks about any loaded block, also from the console.

For another mod's building: add a landmark with just the template, find it with `/steadings locate`, walk through it and collect the positions.
