# Architecture

How the parts of Steadings fit together.

## Features

| Feature | What it does | Base | Builds on |
| --- | --- | --- | --- |
| `landmark` | Configures, generates, remembers and runs landmarks | Yes | `anchor`, `loot`, `resident`, `reaction` |
| `anchor` | The block that marks a landmark, how it behaves and how it is lost | Yes | `landmark` |
| `resident` | Who lives in a landmark, how they behave and come back | Yes | `landmark` |
| `loot` | Fills a landmark's containers | Yes | none |
| `reaction` | What a landmark does when attacked or destroyed | Yes | `landmark`, `resident` |
| `tools` | Commands for modpack creators | No | `landmark`, `resident` |

## Layout

The code is in `modules/`. `common` holds what does not use Minecraft, `minecraft` what uses it the same way on both versions, and `neoforge-1.21.1` and `forge-1.20.1` what differs. Each version's jar is built from `common`, `minecraft` and its own sources, so the packages below are spread over three folders.

A landmark's name is saved inside its reaction rules, the only thing that says it, so a landmark keeps the name it generated with.

A value that differs between versions is passed in, such as the datapack's folder names. Behaviour that differs is written in each version.

Code is in `com.steadings.features.<name>`, one folder for each feature above. The entry points `Steadings` and `SteadingsClient` and the public `api` package stay at the root. `shared` holds what would work in another mod, and `core` the constants, enums and failure types.

A feature has `domain`, `data`, `game` and `client` folders as it needs them, and its `Slice`, with no parts inside. Inside a layer folder, each folder is named after the type of its classes, such as `calculators` or `handlers`. `domain` has no Minecraft imports, and `LayoutTest` enforces the layout.

Each feature registers what it adds in its `Slice`, and the entry point only connects the slices. The order of those calls is the order the game bus runs their listeners in.

`landmark` and the features it builds on import each other: `anchor`, `resident` and `reaction` hold the code that needs a landmark's record, so that each is read in one place. They reach it through `LandmarkRepository` and `LandmarkReportHandler`, which their slices are given.

Ores and other later world generation can overwrite an anchor's spot. The first time the spot of a new landmark is loaded, its block is put back before anything can be taken for destroyed.

`landmark` turns config files into world generation definitions. LandmarkConfigDataSource reads and validates definitions and templates into one snapshot; LandmarkDatapackMapper writes it as template, `steadings:landmark` structure, `random_spread` structure set and biome tag files; LandmarkPackSource offers them as a required in-memory datapack. ResidentElement, in `landmark`, is the pool element that carries residents.

A variant may name an installed template instead of a file. The loader cannot read it, so InstalledTemplateService checks it when a server starts, with the loader's rules, and suspends a landmark it cannot use.

`loot` fills containers. LootContainerProcessor, in the piece's processor list, sets `LootTable` on the container at each of the building's loot positions as the template is placed. Seeding, chunk-by-chunk placement, filling and saving are Minecraft's, so Steadings keeps no loot state.

The mapping is saved with the generated structure's processors. The creator's tables go into the in-memory pack as `loot_table/<path>.json`, or `loot_tables/` on 1.20.1.

`tools` owns the creator commands `validate`, `list`, `info`, `check`, `position` and `timing`. `position` turns a block of a generated building back into the position a landmark file writes. They only read: `validate` runs the loader again, and `check` asks LandmarkStructure the same question generation asks.

`timing` asks it of 64 offered spots, each with no height remembered.

`tools` also owns `/steadings locate`. It asks what `/locate` asks, in the same order (LocateSearchState over each `random_spread` placement, at most 100 rings), and passes over start chunks the landmark state has as destroyed, before looking anything up for them. A start not yet on disk is worked out by loading that chunk to structure starts only, as `/locate` does.

A player's search runs on the server thread through the loader's WorldWorkerManager, one cell for each player in turn (LocateSearchHandler, LocateQueueState), out to the server config's radius, for at most its milliseconds in each tick (LocateBudgetState). A cell that needs a chunk cannot be split, so one step can overrun a tick.

No mixin and no change to structure records. The one thing it writes is its result, to the command storage `steadings:locate`, which Minecraft saves with the world.

`landmark` decides what happens in a chunk the structure set offers. LandmarkStructure draws a variant and, unless the file fixes one, a rotation (PlacementCalculator), checks biome, ocean corners, the drop between the middle and the corners, build height and water under the middle (FootprintEntity), then overlapping buildings (SpacingCalculator, CandidateEntity), and emits one rigid PoolElementStructurePiece, so Minecraft places it, adapts terrain to it, saves it and finds it with `/locate`. Once a chunk's part is placed, ClearingService empties what the file's `clear` asks and lowers the ground around into a slope (SlopeCalculator), and FoundationService fills the gaps left under the building, as its file's `foundation` asks (FoundationCalculator). Minecraft's shaping can leave a thin shelf under a floor with air below, so the ground is the first solid block at or below the height the generator gives the column, not the first solid one met. Asking the generator is slow, so it is asked every 4th column and the ones between are estimated. With a `natural` foundation it also slopes the ground away, up to 12 blocks from the columns the template's bottom stands on. Those are read from the template, because neighbouring chunks may not be made yet, and the distances are worked out once for each template and turn (FootprintService).

Unlike the choice of place, both read the blocks already in the world.

`landmark` also keeps world generation out of landmarks, by each file's `keepOut` (KeepOutHandler). Ores come after buildings too, so an owner-approved mixin on OreFeature refuses single blocks inside one; the landmarks near a chunk being generated are looked up once and remembered for its region. A mixin on SpringFeature, also approved, refuses a spring the same way. Lakes are dug after buildings are placed, also from neighbouring chunks, so an owner-approved mixin on LakeFeature refuses one that would reach a landmark's piece. It reads the structure starts of every chunk within 8 of the one being generated, which Minecraft has ready by then, so chunk order does not matter.

A landmark with `noMonsterSpawns` saves the area its building guards, the margin included, in its record. MonsterSpawnHandler refuses a natural spawn of a monster there through the loader's position check, looking only at the landmarks filed under that chunk. The area is filed once the landmark is registered, so before that first chunk load nothing is refused.

`landmark` also owns what has generated: one `SavedData` per dimension (SavedLandmarkRepository over the game-free LandmarkIndexState). A chunk load queues the chunk; the next tick registers the landmarks starting there from Minecraft's structure starts and confirms anchors there. `api` is the public read contract over that state.

`anchor` owns the `steadings:anchor` block and what a landmark asks of its anchor, including how long a side burns and how far and often particles show. The landmark file says where it goes in the building.

- The landmark file's `anchor` object is checked at load: AnchorSettingsParser for its form, AnchorSettingsMapper for what the game has.
- It is carried as text through the datapack and the generated structure.
- AnchorProcessor, in the piece's processor list, puts the anchor, or the named block, at its position, turned with the building. Without a `block` it is the anchor block.
- With `keep`, the processor leaves the template's block. Registration names it from the template, so from then on it is an ordinary named block.
- ResidentElement runs the processor first, so that no other processor drops the spot before it.

A plain anchor, with no settings, reports its own removal from `onRemove`, which covers every block change of a loaded chunk, including ones no loader event announces. An anchor with settings is recorded as a RealAnchorEntity on its landmark, whatever block it is. An ordinary block reports nothing when removed, so RealAnchorHandler looks at each such anchor every tick its chunk is loaded, one block for each landmark, and only for loaded chunks.

BlockChangeCalculator says what it may turn into. Events name who broke, blew up or undermined it, stop pistons, follow it while it is a falling entity (found wherever it is, and given up only after 20 ticks missing from a loaded place), and add its drops and contact damage. Which faces a thing touches is game-free (TouchCalculator); walls are turned with the building once, as the landmark is registered.

A block is told its landmark's other settings by mixins (owner-approved, `steadings.*.mixins.json`), since nothing else answers for one block's shape, light, fire, mining, blast resistance or sounds. `anchor` also owns where such anchors are: RealSpotState, filled by RealAnchorHandler on the server from the anchors in loaded chunks and sent chunk by chunk to the players who have the chunk, whose clients move their own player and light their own world; a changed spot is relit, and the light engine asks from its own thread. The mixins ask through RealAnchorService and return at once while there is no such anchor anywhere, using ModifyReturnValue or WrapOperation so that other mods' changes still apply.

They change collision shape, suffocation, view blocking, mining speed and `entityInside` by position; the loader's by-position answers (fire, harvest, blast resistance and sounds); the light engine's one question about emission; climbing on LivingEntity; and the path type of mob navigation. QuicksandHandler holds powder snow's rules. Particles and ambient sounds need no mixin: `anchor/client`, the only client code, shows them (RealAmbienceHandler).

Resident slots are part of a landmark's record; `resident` owns their rules (ResidentSlotEntity) and ResidentLifecycleHandler. A slot is one position of the landmark file, counted from the template's corner and turned with the building. Residents spawn on the server thread, never during generation, so the first spawn and every respawn share one path.

A slot waiting for a resident enters a time-ordered queue when its position's chunk loads or its resident dies; an idle tick looks only at the head. The entity carries its landmark, slot and position in persistent data, and a death counts only when its UUID is the slot's occupant.

A resident's facing, speeds and ranges (MannerEntity) are part of its policy.

Resident policies (ResidentPolicyEntity) are part of the slot's Resident and are saved with the slot and the structure by one codec (ResidentMapper). ResidentPolicyHandler applies them with events only: target changes, incoming damage, death drops and experience. It acts only on the entity that is the slot's current occupant, so copied entity data grants nothing.

The home area (`Mob.restrictTo` and vanilla's walk-back goal) is not saved by Minecraft, so it is set up again on every join of a level, after a spawn and after a conversion. Protection applies only while the entity has the configured type.

`landmark` also owns what happens to landmarks. A LandmarkEventEntity is values only: `attacked`, `died` or `destroyed`, the landmark (dimension, type, start chunk), for a resident its slot name, position and entity UUID, and the player responsible when that is certain. LandmarkEventHandler queues events and hands them to one consumer, the reactions, at the end of the server tick, outside block removal and damage code.

There is no public event API.

| Event | Source | Once per |
| --- | --- | --- |
| `attacked` | The damage event: a living occupant lost health or absorption to a real player, not by thorns | damaging hit |
| `died` | the death listener that also frees the slot | entity that held the slot |
| `destroyed` | `AnchorBlock.onRemove`, or the anchor check at chunk load | landmark |

- Attribution is the damage source's responsible entity, and only a real `ServerPlayer`: never a fake player, never earlier damage. An arrow or potion whose owner cannot be found names nobody, and TNT keeps its owner only until reload. A removed anchor names a player only when broken by hand or by a player's explosion; `onRemove` itself cannot tell.
- A villager killed by a zombie dies first and converts afterwards, so the pending `died` is taken back. After a death the slot follows a conversion only if the converted mob joined the world. Living conversions are not asked this, because Minecraft announces several before adding the mob.
- A destroyed landmark's residents still report `attacked` and `died`, so that reactions can differ after destruction. An event records whether the landmark was destroyed when it was noticed: a hit or death in the blast that also takes the anchor is delivered after the landmark is already marked.
- An event also records how many reactions led to it. What a reaction sets off is delivered once more and no further, so reactions cannot answer themselves for ever; a destruction is always delivered.
- A `died` or `destroyed` mark (the slot no longer alive, the landmark destroyed) of a landmark with reactions is written to `steadings_landmarks.dat` synchronously, and the event is delivered only if that succeeded.
- Without reactions such a mark waits for Minecraft's next save. Minecraft's own save writes later and only logs a failure. No event is saved.
- Guarantee: a saved mark does not produce its event again. Not guaranteed: delivery (a crash, stop or failed write loses it), one transaction with inventories or the world, durability against power loss or faulty disks, or anything after the data file is corrupted, deleted or restored on its own. A consumer must treat delivery as at-most-once on that basis.
- A save can lag behind the world in either direction, so after a crash a destroyed landmark's anchor block may be back, or a dead resident may return and later be joined by its replacement.
- Undelivered events are discarded when the server stops. An anchor removed by a tool is unnoticed, and its landmark counts as standing, until its chunk next loads. A resident that takes no health, such as a wolf behind its armor, is not `attacked`.

`reaction` owns what a landmark does about its events. Its limits (LimitsEntity: where reinforcements appear, how many live, the standing range) are written in the same `reactions` object, so they are saved and read back with the rules.

ReactionParser reads the rules from the landmark file; their JSON is carried as text through the datapack, the generated structure and the landmark record, so a generated landmark keeps its rules. A landmark whose saved text a later version cannot read goes on without reactions.

LandmarkMemoryEntity holds standing, used `once` marks, cooldowns and reinforcements. RunReactionsUseCase (game-free) matches rules, records every change, saves synchronously when something must not repeat, and only then acts; a failed save puts the state back. ReactionHandler is the game side.

Lasting attack and flee are grudges on a resident slot. Two goals, added to residents of landmarks with reactions whenever they join a level, keep naming the target (also in brain memory) or walk away (by walk target for brain mobs). `leave` marks a slot departed; its resident is discarded, or refused when it next joins.

Reinforcements carry their landmark in persistent data; a place is saved before the entity is added and freed by refusal, death or removal, and a stale entry is dropped once its last chunk is loaded without it.

- `spacing` is the least distance between copies. LandmarkDatapackMapper writes it as a `random_spread` grid one and a half times as wide, with a separation one below it, and a salt from the id.
- One snapshot per world load: Minecraft creates a new pack repository, and with it a new source, for each world it opens. Nothing is read during generation and `/reload` changes nothing.
- Choosing a place is a pure function of seed, registries, biome source and terrain noise. It reads no chunk and keeps no state, so chunk order, threads and restarts cannot matter. The one cache holds ground heights, up to a limit and per dimension of the running world; a height never differs, so the cache changes only the time taken.
- Vanilla's per-chunk structure random is not used, because every structure starting in a chunk shares it.
- Rivals come from the structure set registry, not from static state. A candidate yields to any higher-priority rival that is eligible by biome, height and terrain and whose building would overlap, copies of its own included. Overlap counts columns for buildings on the same surface, and heights too otherwise.
- Eligibility never asks about the rival's own neighbours, so there is no recursion.
- The chosen variant is saved in the structure piece (its template id), named after the template file. Variants are written sorted by that name, so reordering them in the file changes nothing.
- Own (`steadings:`) tables with no readable file skip the landmark at load. Whether Minecraft accepts a table is known only after the world generation files are built, so LootStartupService, before any chunk generates, sets an unsaved flag on that world's LandmarkStructure to keep it from generating or competing for space.
- Hoppers and crafters are refused as loot containers: a hopper unpacks its table when it ticks, a crafter never does when read.
- Resident settings are fields of the pool element, so they load with the world generation that uses them and are saved with generated structure starts.
- On 1.21.1 the pack declares a known-pack identity, as mod datapacks do, so it does not mark the world's settings experimental. Loose datapacks still do.
- Clients do not have the pack. It holds no synced registry entries, so joining is unaffected.
- Biome entries are optional tag entries, because an unknown biome in a structure would stop the world from loading.

## Where the versions differ

| What | 1.20.1 | 1.21.1 |
| --- | --- | --- |
| Fire, harvest, blast resistance and sounds | Overrides on `BlockState` | Injected into NeoForge's `IBlockStateExtension` |
| An anchor's `drops` | A mixin on `Block.getDrops` | NeoForge's `BlockDropsEvent` |
| Real anchors sent to clients | A `SimpleChannel` | A `CustomPacketPayload` |
| MixinExtras | Bundled in the jar | Comes with NeoForge |

## Design rules

- Keep the mod entry point as composition and registration.
- Use native world generation and persistence. Do not create a second generation engine.
- A landmark definition is not a generated landmark, and a resident slot is not an entity id.
- An unloaded entity is not dead. Avoid duplicate residents, forced loading and global scans.
- Save state on the right thread, at the right moment in the lifecycle.
- Add a public location contract only when its meaning is settled. Other mods stay optional.
