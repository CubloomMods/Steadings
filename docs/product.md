# Product

What Steadings does and does not do.

Steadings is a data-driven framework for inhabited landmarks, for modpack creators. No structure ships with the mod. How to configure it is in the [guide](guide/README.md).

## What it does

- Generates the landmarks a creator configures, from their templates and settings, with weighted variants, terrain suitability and spacing.
- Fills marked containers from loot tables.
- Gives each landmark a persistent identity, dimension, location and anchor.
- Destroys a landmark when its anchor is removed: it leaves Steadings' location results and residents stop respawning. Living residents stay.
- Lets the anchor be any block, with its own behaviour.
- Lets residents respawn, and optionally sets their home area, combat mode, protection and loot.
- Reacts to attacked, died and destroyed events as configured, with standing for each player and landmark.
- Offers an optional API that other mods can use to find landmarks.

## Limits

- Residents keep their native AI. Unsupported custom AI is documented, not worked around.
- There is no aggressive mode. Protection prevents damage, not targeting.
- Native `/locate` and other mods' compasses are not promised to skip destroyed landmarks.
- Chunks are not force-loaded.
- Version 0.3.0 may break 0.2.0 configuration and world generation. No migration is provided.

## Not planned

An NPC engine, an economy, factions, settlement simulation, building integrity simulation, support for every mod, or a required dependency on Equivalent Access.
