# File System — Follow-Up Questions

> **Related docs:** [PROBLEM](./PROBLEM.md) · [DESIGN](./DESIGN.md) · [APPROACH](./APPROACH.md) · [RUBRIC](./RUBRIC.md) · [PITFALLS](./PITFALLS.md)

## 1. How would you add permissions?
Introduce ACL metadata per entry and enforce access checks in API methods.
- *Expected direction:* enforcement lives at the entry point of each operation, not sprinkled inside traversal; the check happens after path resolution, against the resolved entry's metadata. (The PROBLEM's non-functional requirements scope permissions to v3.)

## 2. How would you make search fast at scale?
Maintain secondary indexes by extension/name and update indexes on writes/moves/deletes.
- *Expected direction:* the index is a derived structure, so every mutation path (create, move, delete, rename) must update it in the same operation; a stale index is worse than none. Name the trade: O(1) path lookups stay untouched, search stops scanning the tree, and every write pays a small index cost.

## 3. How would you support snapshots/undo?
Add copy-on-write snapshots or append-only mutation logs with replay.
- *Expected direction:* the mutation log doubles as audit and disaster recovery; copy-on-write snapshots give O(1) capture but share structure, so a mutation must copy the path it touches. Either way, the answer rides the tree's existing parent-child invariants.

## 4. How would you make this thread-safe?
Use lock hierarchy (tree-level vs subtree-level) and avoid deadlocks in move/copy.
- *Expected direction:* the deadlock rule is a global lock ordering: always acquire locks in a fixed tree order (e.g., by path depth then name) for the source and destination of a move. Without one ordering, two opposite-direction moves deadlock.

## 5. How would you support symbolic links?
Add link entry type, cycle detection in traversal, and explicit dereference controls.
- *Expected direction:* three decisions, not one: the new entry type, a hop cap during resolution (symlink cycles like A -> B -> A must fail, not hang), and an API-level choice of which operations follow links and which operate on the link itself (delete the link, not its target).

## 6. How would you handle very large files or huge directories?
Stream file contents instead of loading them into memory, and paginate directory listings (cursor-based `list(dir, cursor, pageSize)`). For huge directories, swap the child map to a structure that supports range scans.
- *Expected direction:* the in-memory baseline breaks at two different scales (file size, entry count) and each gets its own answer; conflating them produces a design that fixes neither.

## 7. How would you version files?
Keep a per-file version list: each write appends an immutable version (content plus timestamp), and reads default to the latest. Old versions are retrievable by index and pruned by a retention policy.
- *Expected direction:* versioning composes with the snapshot answer: per-file versions are fine-grained, tree snapshots are coarse; the interview wants to hear which user need each serves.

## Questions to Ask Back
- "Is search in the base scope?" It is in the functional requirements; the index question is about scale, so the baseline can scan.
- "Are permissions enforced or stored?" The PROBLEM scopes them to v3; the answer decides whether checks gate every operation.
- "What does delete do to a non-empty directory?" Recursive delete, refusal, or an explicit flag: the failure contract (pitfall 5) must say.

## Extension Interactions Worth Naming
- Search index plus move: a move changes paths, not names; the index update must handle both, or moved files vanish from search.
- Snapshots plus symlinks: a snapshot must decide whether it captures the link or the target, and restore must reproduce the same choice.
- Permissions plus traversal: reaching `/a/b/c` may require execute permission on `/a` and `/a/b`, not just read on `c`; the check is per-component, not per-target.

## Mid vs Senior vs Staff
- **Mid** probes features: permissions, search indexes, pagination, versions.
- **Senior** probes consistency: index co-updates, lock ordering, symlink dereference controls.
- **Staff** probes the model's edges: what copy-on-write shares, what the mutation log replays, and which invariants survive distribution.

## Probes Worth Volunteering
- Every mutation path must keep three things in sync: the tree, the parent pointers, and any secondary index; name all three before implementing any one.
- Relative path resolution needs a working-directory concept; say where it lives (per session, not global).

## Beginner vs Staff
A beginner answers each question with a new field or index. A Staff candidate answers each by naming the invariant it stresses and the one rule (lock ordering, index co-update, hop cap) that keeps the feature from corrupting the tree.
