# Java testing conventions

Use the existing JUnit 5 setup. Mirror production packages under src/test/java; one focused ClassNameTest per source owner when meaningful.

- Test observable owned behavior, negative cases, boundaries and regressions. Do not retest dependencies, trivial getters or framework internals.
- Use descriptive lowerCamelCase test names and arrange/act/assert. Keep fixtures fresh and deterministic; use a small file-local setup or factory when it reduces repetition. Override only scenario-specific inputs.
- Prefer real pure value objects and simple test doubles at genuine boundaries. Do not add a mocking library or artificial game wrappers solely to increase coverage.
- Keep ordinary unit tests independent of Minecraft runtime; the current Gradle setup does not put game libraries on the unit-test classpath. Separate runtime checks from unit tests.
- Test worldgen, chunk unload/reload, restart, duplicate prevention, anchor destruction and AI behavior in disposable worlds when relevant. Never access or modify owner saves.
- Run ./gradlew build and relevant Python generator tests when applicable. Report commands, outcomes and unrun runtime checks.
