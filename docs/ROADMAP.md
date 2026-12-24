# v0.3.0 roadmap

One release, delivered as six PRs ([Issue #7](https://github.com/CubloomMods/Steadings/issues/7)). PRs do not bump the version.

| PR | Scope | Status |
| --- | --- | --- |
| 1. World generation | Weighted variants, deterministic placement, terrain suitability, spacing between landmarks | Implemented |
| 2. Loot and definitions | Loot tables, loot markers, landmark definition improvements | Implemented |
| 3. Events | Event detection, attribution and persistence | Implemented |
| 4. Reactions and standing | Reactions to events, standing, commands and lasting resident behaviour, also for destroyed landmarks | Implemented |
| 5. Anchor block | A landmark sets which block its anchor is and how it behaves | Implemented |
| 6. Release readiness | Testing all features together, regression fixes, documentation and release preparation | Planned |

## Checks still open before the release
Not covered by the automated tests or by any run so far:

- A template near the 240-block width limit, in game, across chunk borders.
- Generation time with dense settings, such as `spacing: 1` with `minDistance: 16` and several landmarks.
- A villager resident restocking its trades.
- The water rule seen in a client, on coasts and rivers.
- Loot in a client: renaming in an anvil and saving the template, opening single and double chests, player luck.
- Loot containers from other mods.
- Superflat and modded terrain generators.
- Reactions in a real client: messages, fleeing and chasing as a player sees them, and a real player's death and return.
- Reactions with modded mobs, wardens and residents that change dimension.
- Anchors that are other blocks, in singleplayer, with modded blocks and beside mods that change lighting or collision.

# v0.2.0 roadmap

One release, delivered as three PRs. PRs do not bump the version; the release happens after the third.

| PR | Scope | Acceptance |
| --- | --- | --- |
| 1. Configurable landmarks | User templates and validated definitions; native generation with configurable rarity and biomes; named resident slots with entity ids and NBT; no built-in structures | A landmark added only through config generates with its resident; invalid entries are isolated and reported; disposable-world check |
| 2. Landmark and resident lifecycle | Persistent landmark instances and resident slot identities; anchor destruction; active-location API for compass integration; respawning | Instances and slots survive restart without duplication; destroyed landmarks leave location results and stop respawning; unloaded is never treated as dead; no forced loading |
| 3. Resident policies | Optional movement, targeting, damage, protection and loot policies on native mechanisms | Native behaviour stays the default; unsupported custom AI is documented |

Release v0.2.0 needs disposable-world tests, examples, user documentation, the changelog and owner approval.

All three PRs are implemented and version 0.2.0 is prepared; it is published when the owner pushes the `v0.2.0` tag.

Do not treat this roadmap as implemented behaviour. Validate technical unknowns before each dependent PR; do not introduce speculative architecture. Equivalent Access integration is optional and requires separate repository authorization.
