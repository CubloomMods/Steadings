# Development

How to build, run and release Steadings.

Minecraft 1.21.1 with NeoForge (Java 21) and 1.20.1 with Forge (Java 17); install both JDKs. Exact versions are in `gradle.properties`. Use the Gradle wrapper.

| Command | What it does |
| --- | --- |
| `./gradlew build` | Checks formatting, compiles with Error Prone, tests and builds both jars |
| `./gradlew spotlessApply` | Formats the Java code |
| `./gradlew :neoforge-1.21.1:runClient` or `:runServer` | A development game or server in `run/` |
| `./gradlew :forge-1.20.1:runClient` or `:runServer` | The same for Forge, in `run-forge/` |
| `./gradlew validateLandmarks` | Validates `run/config/steadings`, see [Commands](guide/commands.md#without-joining-a-world) |

A development server needs `eula=true` in the `eula.txt` of its folder.

## Layout

| Folder | Holds |
| --- | --- |
| `modules/common/` | Code that does not use Minecraft, and every test. Compiles for Java 17 |
| `modules/minecraft/` | Minecraft code that is the same on both versions. Not a project: each version compiles it |
| `modules/neoforge-1.21.1/` | The NeoForge version |
| `modules/forge-1.20.1/` | The Forge version |

A version's jar is built into `modules/<name>/build/libs/` and holds `common` and `minecraft` too.

A file moves to `minecraft` when both versions would hold the same text. It moves out, into both, when one version needs it to differ.

Install the commit hook once per clone with `tooling/hooks/install.py --repo PATH`, from a clone of engineering-standards.

## Checking on a server

`python scripts/check/server_check.py <version>`, such as `forge-1.20.1`, starts a throwaway server and checks generation, loot, residents, anchors, announcements, commands and a restart. It needs `run/eula.txt` with `eula=true`, and no other server on its ports.

- `--building <file>` also checks a building saved with a structure block's **Save** button in that version. It must hold a diamond block.
- It checks nothing that needs a player, such as mining an anchor or hitting a resident.

## Measuring performance

Only when asked, and with the machine left alone:

- `python scripts/measure/measure.py --side before=main --side after=HEAD` runs every scenario three times a side.
- `measure_locate.py` and `measure_players.py`, beside it, time `/steadings locate`.
- `--only spacing4,locate-one` limits the scenarios; `--runs` changes the count.
- It compares only commits whose landmark files have `placeOn`, and stops on older ones.
- Results go under `## Performance` in the task's file in [tasks](tasks.md). The one with the latest date is the baseline.

Use disposable worlds for runtime verification. Check dedicated-server compatibility when adding common/server code.

## Releasing

1. Set the version in `gradle.properties`.
2. In `CHANGELOG.md`, name the section `## X.Y.Z - YYYY-MM-DD`, grouped under `Added`, `Changed`, `Fixed` or `Removed`.
3. Merge into `main`. Do not publish intermediate PRs as releases.
4. Run the [server check](#checking-on-a-server) for both versions on the merged commit.
5. With the owner's approval, tag the merged commit `vX.Y.Z` and push the tag.
6. Upload both jars to CurseForge, and update its page from [curseforge.md](curseforge.md).

The workflow runs the checks, builds each version in its own job and checks the tag. It publishes only when all of them pass. It publishes both reproducible jars with a `SHA256SUMS` file, using the changelog section as release notes.

## Try it in the game

Flavours in `devpack/` start a client with a chosen set of mods, through [Packwright](https://github.com/CubloomMods/Packwright).

```
packwright play          # the plus flavour
packwright play vanilla
packwright build         # only builds the jar
```

They need Python 3.15 with Packwright installed. See Packwright's `docs/devpack.md`.
