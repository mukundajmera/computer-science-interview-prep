# File System — Common Pitfalls

> **Related docs:** [PROBLEM](./PROBLEM.md) · [DESIGN](./DESIGN.md) · [APPROACH](./APPROACH.md) · [RUBRIC](./RUBRIC.md) · [FOLLOW-UPS](./FOLLOW-UPS.md)

## 1. Treating paths as raw strings only
Missing normalization for `.` and `..` leads to inconsistent behavior.
- **Signal:** `/a/./b` and `/a/b` resolve to different entries, or `..` above the root escapes the tree.
- **Fix:** normalize at the API boundary: split into components, resolve `.` and `..` (root's `..` is itself), then walk. Never compare raw path strings for equality.
- **Validation:** a fixture set of equivalent spellings (`/a/b`, `/a/./b`, `/a//b`, `/a/c/../b`) all resolve to the same node.

## 2. Breaking parent-child invariants
Move/copy/delete implementations that do not update parent pointers drift the tree.
- **Signal:** after a move, a node's reported path disagrees with its location, or the old parent still lists it.
- **Fix:** treat every structural mutation as two-sided: detach from the old parent (child map and parent pointer) and attach to the new one, in one operation.
- **Validation:** walk the tree from the root after every operation; every node is reachable exactly once and every parent pointer agrees.

## 3. Allowing illegal root mutations
Deleting root or assigning an invalid root name destabilizes the entire structure.
- **Signal:** `delete("/")` succeeds, or the root can be renamed, moved, or given a parent.
- **Fix:** the root is a distinguished node: no delete, no move, no rename, no parent. Reject these at the API boundary with a clear error.
- **Validation:** every root-mutating operation fails cleanly and the tree is untouched.

## 4. Copying directories into their descendants
Without cycle-prevention checks, recursive copy can explode or loop.
- **Signal:** `copy("/a", "/a/b")` never returns, or produces a directory containing itself.
- **Fix:** before a copy or move, walk up from the destination; if the source is an ancestor of (or equal to) the destination, reject the operation.
- **Validation:** the descendant-copy fixture is rejected immediately, and a sibling copy with the same names succeeds.

## 5. Ignoring explicit failure contracts
Ambiguous behavior for missing paths, type mismatches, and duplicate names hurts API reliability.
- **Signal:** some failures return null, others throw, others silently succeed; callers cannot program against the API.
- **Fix:** define the contract once: missing path, not-a-directory, duplicate name, permission denied each have one declared behavior (a specific exception or a typed result), applied uniformly.
- **Validation:** a failure-matrix test sweeps each operation against each failure kind and asserts the declared behavior.

## 6. O(n) child lookups inside hot paths
Using a list of children per directory and scanning it for every path component.
- **Signal:** path resolution slows linearly with directory size; the PROBLEM's O(1) path-component lookup requirement is missed.
- **Fix:** the child map is a hash map keyed by name; lists are only for ordered listing, not lookup.
- **Validation:** resolution cost is flat as a directory grows from 10 to 100,000 entries.

## Pattern Across the Six
A file system is a tree with promises: one parent per node, one root forever, one behavior per failure. Every pitfall here is a promise broken quietly; the validations are how you make the promises checkable.

## Interview Recovery Moves
- Caught on normalization: move it to the API boundary and say why: exactly one place interprets path strings.
- Caught on descendant copy: state the ancestor walk before writing any recursion.
- Caught on drifted parents: redraw the mutation as detach-then-attach and name both sides.

## Beginner vs Staff
A beginner's file system works until paths get weird. A Staff candidate's file system has a normalization layer, a two-sided mutation discipline, a failure matrix, and tests that attack each one on purpose.
