# Changelog

## 0.1.0

### Added
- Training Hall (`steadings:training_hall`): a small stone hall with a `trainer` resident slot, built from vanilla blocks as placeholder art. It is placed every 24 chunks (at least 8 apart) in 17 land biomes.
- Residents: `config/steadings/residents.json` says which entity stands in each slot, optionally per landmark (`landmark/slot`). A sample file is written when it is missing. A resident spawns once, faces the door and never despawns.
- `steadings:resident_element` structure pool element: a structure block in DATA mode with metadata `steadings:<slot>` marks a resident slot.
- With Cristel Lib, each landmark's rarity can be changed or the landmark switched off.
