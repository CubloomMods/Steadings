# Documentation

Applies to the documentation and changelogs of every project that follows these standards. Readers must be able to find an answer by scanning.

<!-- standards-requires: generic/writing-rules.md -->

**DOC-001 — Standard file names (MUST).**

| File | Holds |
| --- | --- |
| `README.md` | What the project is, how to run it, links to the rest |
| `CHANGELOG.md` | What users get in each release |
| `AGENTS.md` | Short index for AI agents |
| `CLAUDE.md` | A pointer to `AGENTS.md` and Claude-specific instructions only |
| `docs/product.md` | What the product does and does not do |
| `docs/architecture.md` | How the parts fit together |
| `docs/development.md` | Setup, commands and release steps |
| `docs/roadmap.md` | Work that is left to do |
| `docs/tasks.md` | The task register: every task and its status |
| `docs/tasks/<task-id>.md` | One task: what was asked and what was learned |
| `ai/standards/` | Synced shared rules, never edited by hand |
| `ai/project/` | Rules that only this project has, and its exceptions |

- Skip a file that would be empty. Do not give its content a different name.
- Other documents go under `docs/`. `LICENSE`, `CONTRIBUTING.md`, `SECURITY.md`, `GOVERNANCE.md` and a package's own `README.md` stay where their tools expect them.
- A repository whose product is documents, such as a standards repository, keeps them in their own folders.
- When one topic needs several files, use a folder with that name, such as `docs/architecture/`, with a `README.md` index.

**DOC-002 — Written to be scanned (MUST).**
- The first line of a document says what the document is for.
- A paragraph has at most 3 sentences.
- A bullet holds one idea.
- Use a list, table or example for steps, options and comparisons.
- Use the word the code and the interface use, and only one word for each thing.

**DOC-003 — One home for each fact (MUST).** State a fact in one document and link to it from the others. `AGENTS.md` links to rules and does not repeat them.

**DOC-007 — Where a rule goes (MUST).**
- A rule about how to code, test, review or work that another project could use goes in the shared standards.
- A project's own files hold only rules that are true of that project alone.
- When asked to document such a rule, change the shared standards and then sync the project.

**DOC-004 — Documents describe today (MUST).**
- Update the owning document in the same change that makes it wrong.
- Delete finished plans, checklists and reports. Git keeps them.
- Task files stay, as a record of their date. A rule that still applies also goes in the document that owns it.
- Keep the reason for a lasting decision in `docs/decisions/`, not in the document that states the current behaviour.
- Remove an item from the roadmap when it is done.

**DOC-005 — Changelog shape (MUST).**
- Sections are `## Unreleased`, then `## X.Y.Z - YYYY-MM-DD`, newest first.
- Groups are `Added`, `Changed`, `Fixed` and `Removed`. Show only groups with entries.
- A repository whose packages are released separately has one changelog per package.
- Only release preparation writes a version and a date.

**DOC-006 — Changelog entries (MUST).**
- One change per bullet, at most 20 words.
- Describe what a user can see or must do, not how it was built.
- Describe the difference from the previous release. Something added and then changed or fixed before release is one `Added` entry; something added and then removed has no entry.
- A first release has only `Added`.
- Entries in one release do not contradict each other.

```markdown
## Unreleased

### Added

- Export a report as CSV from the report screen.

### Fixed

- The app no longer closes when the network drops during a save.
```
