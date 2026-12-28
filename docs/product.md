# Product

What Steadings does and does not do.

Steadings is a data-driven framework for inhabited landmarks, for modpack creators. No structure ships with the mod. How to configure it is in the [guide](guide/README.md).

## What it does

- Runs on Minecraft 1.21.1 with NeoForge and on 1.20.1 with Forge.
- Generates the landmarks a creator configures, from their templates and settings, with weighted variants.
- Lets `spacing` set how rare a landmark is, and keeps two Steadings buildings from overlapping.
- Places a building on land, on water, on the sea floor or at a fixed height.
- Fills the gaps under a building, and on request clears and slopes the ground around it.
- Uses templates the creator saved, or ones an installed mod or datapack ships.
- Places residents, loot and the anchor by position, and fills the containers from loot tables.
- Gives each landmark a persistent identity, dimension, location and anchor.
- Destroys a landmark when its anchor is removed: it leaves Steadings' location results and residents stop respawning. Living residents stay.
- Lets the anchor be any block in one piece, or keeps the building's own, with its own behaviour.
- Lets residents respawn, and optionally sets their home area, combat mode, protection and loot.
- Reacts to attacked, died and destroyed events as configured, with standing for each player and landmark.
- Lets a landmark have a name, and announce what happens to it to the whole server.
- Offers an optional API that other mods can use to find landmarks.

## Limits

- Residents keep their native AI. Unsupported custom AI is documented, not worked around.
- There is no aggressive mode. Protection prevents damage, not targeting.
- Native `/locate` and other mods' compasses are not promised to skip destroyed landmarks.
- Chunks are not force-loaded.
- A new version may break the configuration and worlds of an older one. No migration is provided.

## Not planned

An NPC engine, an economy, factions, settlement simulation, building integrity simulation, support for every mod, or a required dependency on Equivalent Access.
