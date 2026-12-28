# Versions

What differs between Steadings on Minecraft 1.20.1 (Forge) and 1.21.1 (NeoForge).

Landmark files, settings, commands and config folders are the same. What Minecraft itself changed is not:

| What | What to do |
| --- | --- |
| Buildings | Save templates in the version you play. 1.20.1 cannot read one saved in 1.21.1 |
| Item data | 1.21.1 writes items differently, so `nbt` and loot tables that describe items differ |
| Ids | A block, entity, biome or loot table added after 1.20.1 does not exist there |

These behaviours differ:

| What | 1.20.1 | 1.21.1 |
| --- | --- | --- |
| A decorated pot as a loot container | It holds no items in this version, so it gets none | Gets one stack |
| An anchor's `drops` when water washes the block away | The block's own items drop | The `drops` table is used |
