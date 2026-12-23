# Product

## Current release

v0.1.0 provides a built-in Training Hall and configurable resident slots. Main (unreleased) replaces the built-in hall with configurable landmarks. See the root README.

## Target: v0.2.0

Steadings is a lightweight, data-driven framework for inhabited landmarks for modpack creators. No mandatory default structures; the Training Hall may remain an optional example. Creators supply templates, native generation settings (including rarity and biomes), resident entity IDs and optional NBT.

Each generated landmark has a persistent identity, dimension, location and designated anchor. Active landmarks are discoverable; destroying the configured anchor invalidates the landmark, removes it from Steadings location results and stops future resident respawns. Existing residents may continue naturally. Compatible locators must invalidate stale targets; native /locate and unrelated compasses are not promised to honor destruction. Discovery of unexplored structures must be considered separately from already-generated active locations.

Residents retain native AI by default. Optional simple home, passive/aggressive/defensive behavior, respawn, protection and loot policies use supported native mechanisms. Unsupported custom AI is documented rather than worked around. No forced chunk loading.

Non-goals: NPC engine, economy, factions, settlement simulation, building integrity simulation, universal mod compatibility or a mandatory dependency on Equivalent Access. An optional location API may support external integrations.

Exact configuration schema, anchor representation and API signatures are implementation decisions to validate before committing to them.
