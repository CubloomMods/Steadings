# Minecraft and NeoForge conventions

Target Minecraft 1.21.1 / NeoForge 21.1.x; verify exact versions in gradle.properties and actual APIs before implementation.

- Native first: use registries, codecs, structure placement, entity AI, persistence and NeoForge events before custom equivalents. Avoid mixins unless a necessary supported extension point is unavailable and the owner approves.
- Respect registry loading/freeze, worldgen threading, server/client boundaries, chunk and entity lifecycles. Never mutate frozen registries or assume worldgen runs on the server thread.
- Server owns gameplay state. Persist world-scoped state using native mechanisms; never leak state between worlds. Chunk unload is not death. Do not force-load chunks for resident maintenance.
- Prefer events and bounded work over polling. No global entity/world scans or filesystem reads in hot paths. Cache validated configuration; document reload boundaries.
- Preserve native entity behavior by default. Simple supported targeting, damage and AI policies are enough. Document unsupported third-party AI; do not build per-mod workarounds without approval.
- Validate resource IDs, configuration, placement constraints and entity creation results. Missing optional mods or invalid entries must fail predictably with actionable diagnostics.
- Keep native structure records intact. Steadings-owned active-location queries may exclude destroyed landmarks; do not promise native /locate or unrelated compasses will do so.
- Test on disposable worlds and dedicated-server paths where relevant; do not claim universal compatibility from compilation alone.
