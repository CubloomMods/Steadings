# Architecture

## Current (v0.1.0)

Steadings registers a custom resident pool element. ResidentElement and Markers identify slots in native structure templates; ResidentsFile/ResidentsConfig load mappings; SpawnDecision resolves configured residents; ResidentSpawner creates entities. Native worldgen definitions and the Training Hall template ship in resources.

## Target (v0.2.0)

Organize by feature ownership, not mandatory layers. Keep the mod entry point as composition/registration. Introduce packages only when actual responsibilities justify them:

- Landmark/worldgen: validated definitions, native template and placement integration, generation-to-instance handoff.
- Landmark state/location: persistent identity and anchor, active/destroyed state, location queries.
- Resident: slot identity, spawn and respawn lifecycle, entity initialization.
- Policies: movement, targeting, damage and loot; keep within resident ownership until separation is useful.

Use native worldgen and persistence; do not create a second generation engine. Distinguish landmark definitions from generated instances and resident slots from entity UUIDs. Unloaded entities are not dead. Avoid duplicate residents, forced loading and global scans. Persist state on the correct lifecycle/thread boundary.

Before implementation, validate pack registration timing, dimension restrictions, worldgen handoff, anchor removal coverage, safe respawn and unexplored-location discovery. Exact classes and storage formats are not prescribed. Add a public location contract only when its semantics are established; external mods remain optional.
