# Writing rules

Applies to every rule file: shared standards under `generic/`, `architectures/`, `languages/`, `frameworks/`, `domains/` and `profiles/`, and project rules that follow these standards.

<!-- standards-requires: generic/engineering.md -->

**RULE-001 — A rule states what to do now (MUST).** Write it in the present tense as an instruction about code or process. A reader who has never seen the discussion behind it must be able to follow it.

**RULE-002 — No history in rule files (MUST).**
- Decision numbers, decision-record references, approval notes, status, pending work, dates and earlier alternatives belong in `docs/decisions/` or an issue tracker.
- Do not write "as previously approved", "preserve the existing ..." or anything else that depends on an earlier state of the rules or of one codebase.

**RULE-003 — No source projects (MUST).** A shared rule does not name the project it came from or describe one project's situation. Naming a library, package or tool that the rule requires is allowed.

**RULE-004 — Self-contained when distributed (MUST).** A consumer receives only its selected files and their `standards-requires` dependencies. Cite other rules by ID, and declare the file that defines a cited ID as a dependency of the profile that needs it.

**RULE-005 — One home and a stable header (MUST).** Each requirement has one authoritative rule, headed `**PREFIX-NNN — Title (MUST).**`. Never renumber or reuse an ID. Cite the rule instead of restating it.

**RULE-006 — Checkable wording (MUST).**

A reviewer must be able to say whether code complies.

- State one topic per ID; list several requirements as bullets.
- When an exception exists, name the condition that permits it. "When appropriate", "generally" and "meaningful" alone do not name a condition. A word defined in ENG-012 does.
- Say what to do instead of a prohibited pattern when the alternative is not obvious.

**RULE-007 — Examples obey every rule (MUST).** Readers and AI agents copy examples. An example must comply with all applicable rules, or be marked as incorrect or abbreviated.

**RULE-008 — Prefer enforcement to prose (MUST).** When a formatter, linter or test can enforce a rule reliably, add that check and keep the prose to the intent and its exceptions.

**RULE-009 — Place a rule in the highest layer where it is true (MUST).**

Read the first line of a file before adding a rule to it.

| Layer | Holds |
| --- | --- |
| `generic/` | How everyone works and programs |
| `architectures/` | How code is organized, in any language |
| `languages/` | Only what a language does differently |
| `frameworks/` | Only what a framework forces |
| `domains/` | How a kind of content is designed, whatever builds it |
