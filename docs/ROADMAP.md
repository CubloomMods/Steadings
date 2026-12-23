# v0.2.0 roadmap

All steps target one release, not separate versions. PR boundaries are provisional and may be combined when that avoids unnecessary intermediate code. No issue creation is required.

| Step | Scope | Acceptance |
| --- | --- | --- |
| 00 | Conventions and documentation | Agent entry point and authoritative rules; no production changes |
| 01 | Configurable landmarks | User templates and validated definitions; no mandatory default structures |
| 02 | Native generation | Configurable rarity/biomes; verify registry loading and generation |
| 03 | Persistent locations | Unique generated instances survive restart without duplication |
| 04 | Destruction and location API | Anchor removal invalidates location and compatible targets; verify unloaded/unexplored semantics |
| 05 | Resident lifecycle | Configured entities/NBT; respawn only after confirmed death at active landmarks; no duplicates or forced loading |
| 06 | Protection and loot | Optional native event-based policies with documented limits |
| 07 | AI and movement | Native default and simple supported policies; document incompatible AI |
| 08 | Release validation | Disposable-world tests, examples, user docs, changelog and approved v0.2.0 release |

Do not treat this roadmap as implemented behavior. Validate technical unknowns before each dependent step; do not introduce speculative architecture. Equivalent Access integration is optional and requires separate repository authorization.
