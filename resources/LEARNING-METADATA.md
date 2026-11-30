# Learning Metadata Schema

Optional YAML frontmatter a content page can carry so the portal can show
how long it takes, how hard it is, and what to read first. Pages without
frontmatter behave exactly as before; every field is optional, but a page
that carries any learning key should carry `minutes` and `difficulty`.

```markdown
---
minutes: 25
difficulty: 2
prerequisites:
  - 03-hld-concepts/caching/THEORY.md
  - 03-hld-concepts/consistent-hashing/THEORY.md
tags:
  - hld
  - url-shortener
---
# Rest of the page...
```

## Fields

| Field | Type | Meaning |
| --- | --- | --- |
| `minutes` | positive integer | Estimated reading time for the page. |
| `difficulty` | `1`, `2` or `3` | 1 = beginner, 2 = intermediate, 3 = advanced. The portal's existing beginner/intermediate/advanced labels map 1:1. |
| `prerequisites` | list of repo-relative markdown paths | Pages to read first. Every path must exist, and the graph across pages must stay acyclic. |
| `tags` | list of strings | Free-form topic labels for grouping and search. |

Inline lists (`tags: [a, b]`) and block lists (as above) are both accepted.

## Rules

- Frontmatter must start on the first line of the file (`---` fence).
- Unknown keys are ignored, so the block can grow without breaking older
  readers.
- `prerequisites` paths are repo-relative (they start at the repository
  root, e.g. `02-lld-projects/lru-cache/PROBLEM.md`), must not be absolute
  or contain `..`, and must point at files that exist.
- The prerequisite graph must not contain a cycle.

## Tooling

- `apps/portal/src/content/learning-metadata.ts` parses the block at build
  time (hand-written parser, no yaml package).
- `apps/portal/src/content/registry.ts` exposes the parsed metadata through
  `getLearningMetadataByPath()` / `getLearningMetadataForPath()`.
- `scripts/check_learning_metadata.py` validates every frontmatter block in
  the content roots: field shapes, prerequisite existence, and cycles.
- `apps/portal/tests/site-learning-metadata.test.mjs` covers the parser and
  the seeded anchor pages.
