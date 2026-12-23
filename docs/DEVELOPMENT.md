# Development

Java 21, Minecraft 1.21.1, NeoForge; exact versions in gradle.properties. Use the Gradle wrapper.

- ./gradlew build — compile, test and build.
- ./gradlew runClient — development client (configured in build.gradle).
- python tools/make_steadings.py — regenerate current bundled structure data.
- python -m unittest discover tools/tests — verify current generator output.

The Python generator commands describe v0.1.0 and may change when bundled structures are removed. Use disposable worlds for runtime verification. Check dedicated-server compatibility when adding common/server code.

Release: update gradle.properties and CHANGELOG.md for the intended version, merge approved work, then tag the merged commit vX.Y.Z with owner approval. Existing GitHub workflow builds/tests and publishes the jar and SHA256SUMS. Do not publish intermediate PRs as releases. See README for current release details.
