# Commands

Commands for checking your landmarks in game. All need permission level 2 (operator, or a world with cheats).

| Command | What it answers |
| --- | --- |
| `/steadings validate` | What is wrong with the files in `config/steadings/`, as they are now. |
| `/steadings list` | Which landmarks this world loaded, and how many of each are standing or destroyed. |
| `/steadings info` | The nearest known landmark: position, your standing and every resident slot. |
| `/steadings check <landmark>` | Why it would or would not generate in the chunk you are in. |
| `/steadings locate <landmark>` | Where the nearest landmark that has not been destroyed is. |

- All of them only read. Nothing is placed or changed.
- `list` and `info` know only landmarks in the current dimension that have been generated and loaded.

## After editing a file
1. Run `/steadings validate`.
2. Fix what it names. At most 20 problems are shown in chat; the log has them all.
3. Reopen the world or restart the server. `/reload` changes nothing.

`validate` also names biomes and entities that the world does not have. Loot tables from other mods are only checked when the world opens, so read the log for those.

## When a landmark does not show up
Stand where you expected it and run `/steadings check <landmark>`. It answers two things:

- **Spacing:** whether this chunk is one the landmark is tried in (`spacing`, `frequency`, `exclusionZone`).
- **Ground:** the first rule that keeps it out: biome, water, terrain, world height or `minDistance`.

To see one in a new place, use `/steadings locate`. Minecraft's `/place structure` builds the template but does not make it a landmark: it has no residents and is not tracked.
