# Git branches, tasks, commits and pull requests

How work is tracked and published.

**GIT-001 — Cohesive task identity (MUST).**
- A task is one functional outcome or closely related feature, delivered in one or more complete vertical slices.
- Assign each task a four-digit sequential **project-local task ID** (`0001`, `0002`, `0003`, …), independent of GitHub issue numbers, release numbers or other trackers.
- Do not inflate one task to cover unrelated capabilities.
- Do not split one small capability into dozens of mechanical tasks.

**GIT-002 — Branch and PR sequence (MUST).**
- Name branches `<type>/<task-id>-<pr-sequence>-<short-kebab-description>`, e.g. `feature/0001-01-configurable-landmarks`.
- The two-digit sequence starts at `01` for a task's first PR and advances for later separate PRs, such as `fix/0001-02-correct-landmark-placement`.
- A fix or extension that needs a new PR keeps its task number. A new task gets the next project-local ID.
- Choose the prefix (`feature`, `fix`, `refactor`, `chore`, `test`) by what the PR actually does.

**GIT-003 — Pull request titles (MUST).**
- A PR title begins with the four-digit project task ID and two-digit PR sequence: `[0001-01]` for the first PR of task `0001`, `[0001-02]` for a later distinct PR.
- Example: `[0001-01] Implement configurable landmarks`.
- The PR body links the task record and related GitHub issues. GitHub issue numbers do not replace the internal ID.
- Do not abbreviate task IDs (`1` or `01`): IDs are four digits and sequences two (`01`, `02`) by default.
- Tasks that keep an ID assigned before adoption (GIT-005) use that ID in branches and PR titles.

**GIT-004 — Vertical PR boundaries (MUST).**
- Each PR should deliver a cohesive, independently reviewable and working vertical slice: behavior, dependencies/wiring, tests and relevant documentation.
- Several PRs for one task are appropriate when they divide substantial implementation or follow-up work into meaningful outcomes.
- Do not make a separate PR per file, layer, method or routine correction.
- While a PR is open, apply review corrections to its existing branch; do not increment its sequence for each fix commit.
- Use `-02`, `-03`, etc. for new PRs after an earlier PR is completed or for distinct approved slices.

**GIT-005 — Tracking (MUST).**
- Assign and track project task IDs in the task register, `docs/tasks.md`.
- The register is a table with the columns `Task`, `What`, `Status` and `Pull requests`.
- The status is `Planned`, `In progress`, `In review`, `Done` or `Dropped`.
- The pull request that changes a task's status updates its row. The one that finishes the task sets `Done`.
- A GitHub issue may describe a task, but its number never determines the task ID.
- Record the internal task ID and link its PRs, follow-up fixes and relevant issues in the register.
- Avoid silently reusing IDs or renumbering historical tasks.
- Existing repositories may retain assigned task IDs on adoption.

**GIT-006 — Meaningful commits (MUST).** Use the fewest coherent commits that preserve useful review/history checkpoints. Do not create ten commits for tiny wording changes.

**GIT-007 — Permissions (MUST).**
- The task, or the skill or workflow invoked for it, decides how far an agent goes: commit, push, pull request, merge, tag or deploy.
- When it does not say, ask.
- Permission to write code is not permission to publish it.
- An agent skips the branch and pull request only when the developer says so for that change.

**GIT-008 — Merge safety (MUST).** Review diff, CI, status, target branch and side effects before merge. Never force-push shared integration branches without explicit approval.

**GIT-009 — Releases (MUST).**

Version changes and tags belong to release preparation unless explicitly approved otherwise. Tag the exact tested release commit and verify published assets.

A consumer may formally override branch naming when it has a documented reason. The naming default must not trigger renaming an in-progress branch without checking its remote and PR state.

**GIT-010 — Task files (MUST).**
- Every task has a file, `docs/tasks/<task-id>.md`, written before its code.
- `## Task` says what was asked. `## Done when` says what must be true, for the developer to correct.
- `## Notes` keeps decisions, surprises and what was not verified.
- `## To check` lists what only the developer can check, as `- [ ]` boxes.
- `## Done when` and `## To check` hold only what can be met before the task's last pull request merges.
- What follows the merge, such as tagging or publishing, is not a condition of the task, release preparation included.
- `## Performance` holds the task's measurements (TEST-017).
- Leave out an empty section. Link to issues and pull requests instead of copying them.
- A task with an open box is not `Done`.
- Tasks finished before the project adopted task files need none.
