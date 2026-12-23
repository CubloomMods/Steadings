# Independent PR review

Read the actual base/head diff, relevant conventions and affected callers. Compare behavior before and after; inspect unchanged dependencies where necessary.

Prioritize correctness, data loss, duplication, lifecycle/thread safety, server/client boundaries, performance and architecture. Identify unnecessary complexity and missing meaningful tests. Separate confirmed defects from risks and preferences; cite file and line evidence, impact and a concrete correction. Do not invent findings or assume tests ran. Review scope and documentation consistency. Report blockers first, then nonblocking findings and verification gaps. If none, say so. Do not edit or merge during a review unless authorized.
