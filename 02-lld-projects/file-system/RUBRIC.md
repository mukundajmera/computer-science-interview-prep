# File System — Interview Scoring Rubric

> **Related docs:** [PROBLEM](./PROBLEM.md) · [DESIGN](./DESIGN.md) · [APPROACH](./APPROACH.md) · [PITFALLS](./PITFALLS.md) · [FOLLOW-UPS](./FOLLOW-UPS.md)

| # | Dimension | Weight | Key Signal |
|---|-----------|--------|------------|
| 1 | Requirements clarity | 15% | Correct scope for in-memory FS and path semantics |
| 2 | Entity modeling | 25% | Clean `FileSystem` / `Directory` / `FileSystemEntry` / `File` split |
| 3 | Tree operations correctness | 25% | Reliable create/delete/move/copy with parent-child consistency |
| 4 | Error handling and edge cases | 20% | Invalid paths, root rules, self-copy prevention |
| 5 | Extensibility and communication | 15% | Search/metadata/thread-safety extension strategy |

## Score Anchors

### 1 — Weak
- Blurs file vs directory responsibilities.
- Path resolution contracts are vague.
- Omits failure behavior.

### 3 — Acceptable
- Correct base entity model.
- Supports core operations with reasonable validation.
- Mentions complexity and edge cases.

### 5 — Strong
- Enforces invariants around tree structure and root behavior.
- Handles move/copy/search edge cases cleanly.
- Explains clear extension path for permissions/search/indexing/concurrency.

## What Each Dimension Looks Like
| Dimension | Weak | Solid | Strong |
|---|---|---|---|
| Requirements clarity | Starts coding with no scope | Fixes in-memory scope, one root `/`, unique names per directory | Also asks the questions in `PROBLEM.md` (links, permission model, locking, trash) and says which are deferred |
| Entity modeling | One class holds files and directories | `FileSystemEntry` with `File` and `Directory` (the Composite from `APPROACH.md`) | Also explains why `Directory.getSize()` sums children and `File.getSize()` is the content length |
| Tree operations | Move and copy forget the parent link | Parent and child maps stay consistent after each operation | Handles copy into itself and a missing destination directory before changing anything |
| Error handling | Returns nothing on a bad path | Rejects empty paths, root deletes and duplicate names | Lists each failure case from `APPROACH.md` Step 5 and tests it |
| Extensibility | Hard-coded search by name | Names the Visitor (v2) for search and size | Gives the optimisation table: HashMap child lookup is O(1) instead of an O(n) scan, and an extension index avoids a full scan |

## Quick Probes
1. What does `mv /a /a/b` do? A strong answer rejects moving a directory into its own subtree.
2. What should `rm /` do? The root is protected.
3. `ls` on a path that does not exist: a clear failure result, not an exception from deep in the tree.
4. Which operations need a lock in the thread-safe v3? Concurrent creates in the same directory, per the concurrency list in `APPROACH.md`.

## Cross-links
- [Problem](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Design](./DESIGN.md)
- [Follow-ups](./FOLLOW-UPS.md)
- [Pitfalls](./PITFALLS.md)
- [Strong answer](./STRONG-ANSWER.md)
- [Code walkthrough](./CODE-WALKTHROUGH.md)
