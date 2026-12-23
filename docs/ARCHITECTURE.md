# Architecture

## Current (0.2.0 and unreleased 0.3.0 work)

`landmark` turns config files into world generation definitions. LandmarkLoader reads and validates definitions and templates into one LandmarkSnapshot; LandmarkDatapack writes it as template, `steadings:landmark` structure, `random_spread` structure set and biome tag files; LandmarkPackSource offers them as a required in-memory datapack. `resident` holds the pool element that carries residents.

`loot` owns loot markers. A template's container named `steadings:<name>` gets the table the landmark maps to that name: LootContainerProcessor, in the piece's processor list, removes the name and sets `LootTable` as the template is placed. Seeding, chunk-by-chunk placement, filling and saving are Minecraft's, so Steadings keeps no loot state. The mapping is saved with the generated structure's processors. The creator's tables go into the in-memory pack as `loot_table/<path>.json`.

`generation` decides what happens in a chunk the structure set offers. LandmarkStructure draws a variant and rotation (PlacementDraw), checks build height, biome, water and terrain (Footprint), then spacing against different landmarks (Spacing, Candidate), and emits one rigid PoolElementStructurePiece, so Minecraft places it, adapts terrain to it, saves it and finds it with `/locate`.

`instance` owns what has generated: one `SavedData` per dimension (LandmarkSavedData over the game-free LandmarkIndex). A chunk load queues the chunk; the next tick registers the landmarks starting there from Minecraft's structure starts and confirms anchors there. The `steadings:anchor` block reports its own removal from `onRemove`, which covers every block change of a loaded chunk, including ones no NeoForge event announces. `api` is the public read contract over that state.

Resident slots are part of a landmark's record; `resident` owns their rules (ResidentSlot) and ResidentLifecycle. A slot is one marker. Residents spawn on the server thread, never during generation, so the first spawn and every respawn share one path. A slot waiting for a resident enters a time-ordered queue when its marker's chunk loads or its resident dies; an idle tick looks only at the head. The entity carries its landmark and marker in persistent data, and a death counts only when its UUID is the slot's occupant.

Resident policies (ResidentPolicy) are part of the slot's Resident and are saved with the slot and the structure by one codec (ResidentCodec). ResidentPolicies applies them with events only: target changes, incoming damage, death drops and experience. It acts only on the entity that is the slot's current occupant, so copied entity data grants nothing. The home area (`Mob.restrictTo` and vanilla's walk-back goal) is not saved by Minecraft, so it is set up again on every join of a level, after a spawn and after a conversion. Protection applies only while the entity has the configured type.

- One snapshot per world load: Minecraft creates a new pack repository, and with it a new source, for each world it opens. Nothing is read during generation and `/reload` changes nothing.
- Generation is a pure function of seed, registries, biome source and terrain noise. It reads no chunk, keeps no state and caches nothing, so chunk order, threads and restarts cannot matter. Vanilla's per-chunk structure random is not used, because every structure starting in a chunk shares it.
- Rivals come from the structure set registry, not from static state. A candidate yields to any higher-priority rival of a different landmark within range that is eligible by biome, height and terrain. Eligibility never asks about the rival's own neighbours, so there is no recursion. A rival's `exclusionZone` is not evaluated, because a structure cannot reach the generator state it needs.
- The chosen variant is saved in the structure piece (its template id), named after the template file. Variants are written sorted by that name, so reordering them in the file changes nothing.
- Own (`steadings:`) tables with no readable file skip the landmark at load. Whether Minecraft accepts a table is known only after the world generation files are built, so LootStartupCheck, before any chunk generates, sets an unsaved flag on that world's LandmarkStructure to keep it from generating or competing for space.
- Hoppers and crafters are refused as loot containers: a hopper unpacks its table when it ticks, a crafter never does when read.
- Resident settings are fields of the pool element, so they load with the world generation that uses them and are saved with generated structure starts.
- The pack declares a known-pack identity, as mod datapacks do, so it does not mark the world's settings experimental. Loose datapacks still do.
- Clients do not have the pack. Known-pack syncing is per pack on NeoForge and this pack holds no synced registry entries, so joining is unaffected.
- A reference to a missing structure set stops the world from loading and cyclic exclusion zones overflow the stack, so an exclusion zone may only name a set shipped by Minecraft or an installed mod.
- Biome entries are optional tag entries, because an unknown biome in a structure would stop the world from loading.

## Design goals (v0.2.0)

Organize by feature ownership, not mandatory layers. Keep the mod entry point as composition/registration. Introduce packages only when actual responsibilities justify them:

- Landmark/worldgen: validated definitions, native template and placement integration, generation-to-instance handoff.
- Landmark state/location: persistent identity and anchor, active/destroyed state, location queries.
- Resident: slot identity, spawn and respawn lifecycle, entity initialization.
- Policies: home area, targeting, damage and loot, owned by resident.

Use native worldgen and persistence; do not create a second generation engine. Distinguish landmark definitions from generated instances and resident slots from entity UUIDs. Unloaded entities are not dead. Avoid duplicate residents, forced loading and global scans. Persist state on the correct lifecycle/thread boundary.

Before implementation, validate pack registration timing, dimension restrictions, worldgen handoff, anchor removal coverage, safe respawn and unexplored-location discovery. Exact classes and storage formats are not prescribed. Add a public location contract only when its semantics are established; external mods remain optional.
