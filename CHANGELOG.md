# Changelog

## Unreleased

### Added
- Landmarks are defined by files: `config/steadings/landmarks/<id>.json` with a structure template in `config/steadings/templates/`. Each sets its biomes, spacing, separation, frequency, terrain handling and resident slots, and can be switched off.
- Resident `nbt` is SNBT text and is applied after the game's own spawn setup.
- Broken definitions and templates are skipped and reported; the rest load.
- A landmark can keep away from one vanilla or mod structure set with `exclusionZone`.

### Changed
- The Training Hall is an example, switched off, written to the config folder on the first start. It no longer generates by itself.
- Residents are no longer tied to a small area around their marker.

### Removed
- `config/steadings/residents.json`; residents are now part of each landmark file.
- Rarity and on/off settings through Cristel Lib; use the landmark file.

## 0.1.0

### Added
- Training Hall (`steadings:training_hall`): a small stone hall with a `trainer` resident slot, built from vanilla blocks as placeholder art. It is placed every 24 chunks (at least 8 apart) in 17 land biomes.
- Residents: `config/steadings/residents.json` says which entity stands in each slot, optionally per landmark (`landmark/slot`). A sample file is written when it is missing. A resident spawns once, faces the door and never despawns.
- `steadings:resident_element` structure pool element: a structure block in DATA mode with metadata `steadings:<slot>` marks a resident slot.
- With Cristel Lib, each landmark's rarity can be changed or the landmark switched off.
