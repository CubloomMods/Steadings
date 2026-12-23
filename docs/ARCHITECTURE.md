# Architecture

## Current (main, unreleased)

`landmark` turns config files into world generation. LandmarkLoader reads and validates definitions and templates into one LandmarkSnapshot; LandmarkDatapack writes it as ordinary jigsaw structure, structure set, template pool and biome tag files; LandmarkPackSource offers them as a required in-memory datapack. `resident` holds the pool element that spawns residents.

`instance` owns what has generated: one `SavedData` per dimension (LandmarkSavedData over the game-free LandmarkIndex). A chunk load queues the chunk; the next tick registers the landmarks starting there from Minecraft's structure starts and confirms anchors there. The `steadings:anchor` block reports its own removal from `onRemove`, which covers every block change of a loaded chunk, including ones no NeoForge event announces. `api` is the public read contract over that state.

Resident slots are part of a landmark's record; `resident` owns their rules (ResidentSlot) and ResidentLifecycle. A slot is one marker. Residents spawn on the server thread, never during generation, so the first spawn and every respawn share one path. A slot waiting for a resident enters a time-ordered queue when its marker's chunk loads or its resident dies; an idle tick looks only at the head. The entity carries its landmark and marker in persistent data, and a death counts only when its UUID is the slot's occupant.

Resident policies (ResidentPolicy) are part of the slot's Resident and are saved with the slot and the structure by one codec (ResidentCodec). ResidentPolicies applies them with events only: target changes, incoming damage, death drops and experience. It acts only on the entity that is the slot's current occupant, so copied entity data grants nothing. The home area (`Mob.restrictTo` and vanilla's walk-back goal) is not saved by Minecraft, so it is set up again on every join of a level, after a spawn and after a conversion. Protection applies only while the entity has the configured type.

- One snapshot per world load: Minecraft creates a new pack repository, and with it a new source, for each world it opens. Nothing is read during generation and `/reload` changes nothing.
- Resident settings are fields of the pool element, so they load with the world generation that uses them and are saved with generated structure starts.
- The pack declares a known-pack identity, as mod datapacks do, so it does not mark the world's settings experimental. Loose datapacks still do.
- Clients do not have the pack. Known-pack syncing is per pack on NeoForge and this pack holds no synced registry entries, so joining is unaffected.
- A reference to a missing structure set stops the world from loading and cyclic exclusion zones overflow the stack, so an exclusion zone may only name a set shipped by Minecraft or an installed mod.
- Biome entries are optional tag entries, because an unknown biome in a structure would stop the world from loading.

## Target (v0.2.0)

Organize by feature ownership, not mandatory layers. Keep the mod entry point as composition/registration. Introduce packages only when actual responsibilities justify them:

- Landmark/worldgen: validated definitions, native template and placement integration, generation-to-instance handoff.
- Landmark state/location: persistent identity and anchor, active/destroyed state, location queries.
- Resident: slot identity, spawn and respawn lifecycle, entity initialization.
- Policies: home area, targeting, damage and loot, owned by resident.

Use native worldgen and persistence; do not create a second generation engine. Distinguish landmark definitions from generated instances and resident slots from entity UUIDs. Unloaded entities are not dead. Avoid duplicate residents, forced loading and global scans. Persist state on the correct lifecycle/thread boundary.

Before implementation, validate pack registration timing, dimension restrictions, worldgen handoff, anchor removal coverage, safe respawn and unexplored-location discovery. Exact classes and storage formats are not prescribed. Add a public location contract only when its semantics are established; external mods remain optional.
