# Product

## Current release

Version 0.2.0 generates only the landmarks a creator configures; no structure ships with the mod. Landmarks are remembered, can be destroyed through their anchor and are queryable; residents can respawn and have optional combat, home, protection and loot settings. See the root README.

## v0.3.0 (in progress)

Planned in [Issue #7](https://github.com/CubloomMods/Steadings/issues/7). Done so far, unreleased: weighted variants, terrain suitability, spacing between landmarks and loot tables for marked containers, detection of attacked, died and destroyed events, configurable reactions to them with standing for each player and landmark, and anchors that can be any block, with their own behaviour. v0.3.0 may break v0.2.0 configuration and world generation; no migration is provided.

## Scope: v0.2.0

Steadings is a lightweight, data-driven framework for inhabited landmarks for modpack creators. No built-in structures. Creators supply templates, native generation settings (including rarity and biomes), resident entity IDs and optional NBT.

Each generated landmark has a persistent identity, dimension, location and designated anchor. Active landmarks are discoverable; destroying the configured anchor invalidates the landmark, removes it from Steadings location results and stops future resident respawns. Existing residents may continue naturally. Compatible locators must invalidate stale targets; native /locate and unrelated compasses are not promised to honor destruction. Discovery of unexplored structures must be considered separately from already-generated active locations.

Residents retain native AI by default. Optional simple home, passive/defensive combat, respawn, protection and loot policies use supported native mechanisms. There is no aggressive mode: hostile mobs and golems already fight natively, and adding targets to other mobs is out of scope. Protection prevents damage, not targeting. Unsupported custom AI is documented rather than worked around. No forced chunk loading.

Non-goals: NPC engine, economy, factions, settlement simulation, building integrity simulation, universal mod compatibility or a mandatory dependency on Equivalent Access. An optional location API may support external integrations.

Exact configuration schema, anchor representation and API signatures are implementation decisions to validate before committing to them.
