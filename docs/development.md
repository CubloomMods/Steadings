# Development

How to build, run and release Steadings.

Java 21, Minecraft 1.21.1, NeoForge; exact versions in gradle.properties. Use the Gradle wrapper.

- ./gradlew build — check formatting, compile with Error Prone, test and build.
- ./gradlew spotlessApply — format the Java code.
- ./gradlew runClient — development client (configured in build.gradle).
- ./gradlew runServer — development dedicated server in run/; it needs run/eula.txt.

Install the commit hook once per clone with `tooling/hooks/install.py --repo PATH`, from a clone of engineering-standards.

## Measuring performance

Only when asked, and with the machine left alone:

- `python scripts/measure/measure.py --side before=main --side after=HEAD` runs every scenario three times a side.
- `--only spacing4,locate-one` limits the scenarios; `--runs` changes the count.
- It compares only commits whose landmark files have `placeOn`, and stops on older ones.
- Results go under `## Performance` in the task's file in [tasks](tasks.md). The one with the latest date is the baseline.

Use disposable worlds for runtime verification. Check dedicated-server compatibility when adding common/server code.

## Releasing

1. Set the version in `gradle.properties`.
2. In `CHANGELOG.md`, name the section `## X.Y.Z - YYYY-MM-DD`, grouped under `Added`, `Changed`, `Fixed` or `Removed`.
3. Merge into `main`. Do not publish intermediate PRs as releases.
4. With the owner's approval, tag the merged commit `vX.Y.Z` and push the tag.

The workflow builds, tests and checks the tag. It publishes the reproducible jar with a `SHA256SUMS` file, using the changelog section as release notes.
