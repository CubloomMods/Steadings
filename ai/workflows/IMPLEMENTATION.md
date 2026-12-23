# Implementation workflow

1. Inspect the task branch, relevant conventions, current code and product contract. Identify existing reusable behavior and verify platform APIs.
2. Define scope, acceptance criteria, affected files, meaningful tests and blockers. Obtain approval for material architecture or product changes before implementation.
3. Implement the smallest complete vertical change. Keep source, tests and documentation consistent. Remove superseded code within scope; avoid unrelated refactors.
4. Self-review correctness, ownership, performance, compatibility and simplicity. Run relevant checks and inspect the diff.
5. Report changes, actual verification, remaining limitations and decisions requiring approval.

One task = one branch = one PR by default; corrections stay there. Explicit owner authorization permits direct main documentation changes. Prefer the fewest coherent commits; do not create issues, branches, PRs, tags or releases without authorization. Never merge or publish without approval. Multiple PRs may target the same release; do not bump versions per PR.
