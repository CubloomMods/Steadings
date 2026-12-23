# General engineering conventions

- Build the simplest complete, correct solution needed now. Reuse suitable code and native APIs; do not introduce speculative abstractions, dependencies, layers or duplicated state.
- One capability, one canonical implementation. Vary typed inputs rather than duplicate equivalent operations. Separate only when actual semantics or lifecycle differ.
- Organize by feature, then responsibility. One primary declaration per file; private implementation details may remain with their owner. Avoid unowned Utils, Helpers and Common packages.
- Prefer encapsulation, composition and explicit dependencies. Introduce interfaces only for meaningful contracts. Keep entry points and event handlers focused.
- Use typed contracts, descriptive names and actionable errors. Document non-obvious invariants, not obvious lines of code.
- During the current early development phase, replace superseded contracts directly; do not add legacy aliases or migration shims without an approved need. This never authorizes deleting or corrupting existing worlds. Report compatibility risks and obtain approval for destructive changes.
- Keep secrets, private data and owner saves out of source, tests and logs.
- One authoritative home per rule: general principles here, Java style in JAVA.md, game constraints in MINECRAFT.md, testing in JAVA_TESTING.md, process in workflows, product requirements in docs. Update affected documentation with implementation; do not duplicate rules.
- Report actual verification and limitations. Do not treat passing unit tests as proof of in-game compatibility.
