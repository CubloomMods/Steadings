# Reviewing a change

How to review a pull request or a branch that someone else wrote.

<!-- standards-requires: generic/git.md, generic/implementation.md, generic/testing.md -->

**REVIEW-001 — Read the whole change (MUST).**
- Read the diff between the base and the head, the rules it touches and the code that calls it.
- Compare behavior before and after.

**REVIEW-002 — Report evidence (MUST).**
- Look first for wrong behavior, data loss, lifecycle and concurrency errors, and broken boundaries.
- Look for wasted work in code that runs often (ENG-015).
- A performance finding says how often the code runs and on how much data. It is a risk unless measured.
- Each finding names the file and line, what goes wrong and a concrete fix.
- Mark each finding as a confirmed defect, a risk or a preference.
- List blockers first, then other findings, then what was not verified.
- When nothing is wrong, say so.

**REVIEW-003 — A review only reads (MUST).** Do not edit or merge during a review unless the task asks for it.

**REVIEW-004 — Read every new comment (MUST).**
- Read it as someone who has not seen the code.
- A comment that only repeats the name, or needs the code to be understood, is a finding.

