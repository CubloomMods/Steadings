# Versions

What differs between Steadings on Minecraft 1.20.1 (Forge) and 1.21.1 (NeoForge).

Landmark files, settings, commands and config folders are the same. What Minecraft itself changed is not:

| What | What to do |
| --- | --- |
| Buildings | Save templates in the version you play. 1.20.1 cannot read one saved in 1.21.1 |
| Item data | 1.21.1 writes items differently, so `nbt` and loot tables that describe items differ |
| Ids | A block, entity, biome or loot table added after 1.20.1 does not exist there |

One behaviour differs:

- An anchor's `drops` replaces what a player or an explosion gets. On 1.20.1, a block broken by a command or a tool that names no breaker may drop its own items.
