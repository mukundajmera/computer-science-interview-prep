# Unix POSIX Virtual File System (VFS) - Follow-Up Questions

## Follow-up questions

1. **How would you implement concurrent access (locking) in this VFS?**
   - **Answer**: Implement read/write locks (e.g., `ReentrantReadWriteLock` in Java, `threading.RLock` in Python) at the `Inode` level. Directory modifications (like `link`, `unlink`) require locking the parent directory's Inode.
   - *Expected direction:* name the lock-ordering rule next: always acquire locks parent-before-child along the path, or concurrent `rename`-style operations can deadlock two directories.

2. **How would you handle mounting another filesystem?**
   - **Answer**: Add a `mountPoint` flag or reference in the `Inode` or a global Mount Table. During path resolution, if a directory is a mount point, traverse into the root Inode of the mounted VFS.
   - *Expected direction:* resolution crosses the boundary transparently; the caller's path string does not change, only the inode the traversal lands on does.

3. **How does standard Unix differ from this in-memory model regarding memory exhaustion?**
   - **Answer**: Unix uses a block-based storage model (e.g., 4KB blocks) mapped via direct, indirect, and doubly-indirect pointers. This in-memory model uses contiguous byte arrays, which can fragment memory and cause OutOfMemory errors for large files.
   - *Expected direction:* the block model caps per-file allocation granularity and lets large files grow incrementally; the contiguous array pays the whole file's cost up front and on every resize.

4. **How do you model a file that is unlinked while still open?**
   - **Answer**: The inode's lifetime is governed by both its `linkCount` (directory references) and its open file descriptors. `unlink` drops the link count to zero but the inode survives until the last `FileDescriptor` closes; the data is freed only when both reach zero.
   - *Expected direction:* this is the canonical probe from the interviewer's list below, and the answer is a second reference count, not a flag.

5. **How would you support rename?**
   - **Answer**: Remove the old dirent and add a new one pointing at the same inode, adjusting `..` in the child when a directory moves. The inode itself never changes; only naming does.
   - *Expected direction:* rename being a dirent-only operation is the payoff of the inode/dirent split; if rename touches file data, the model is wrong.

## Variants and extensions
- **Block-Based Storage**: Rewrite the `Inode` data representation to use a list of fixed-size blocks (e.g., `byte[4096]`) rather than a single contiguous array.
- **User and Group Permissions**: Expand the simple octal mask to check against a current `uid` and `gid`.

## Interviewer probes to prepare
- "What happens to the open `FileDescriptor` if I call `unlink` on the file while it is open?" (Standard Unix keeps the file alive until the FD is closed, meaning ref count must also include open FDs).
- "How do you handle `.` and `..` in path resolution?" (They are real dirents in the model: `.` points at the directory's own inode, `..` at its parent's, so resolution needs no string special-casing beyond the root, whose `..` is itself.)

6. **How would you add file locking (advisory locks like flock)?**
   - **Answer**: Keep a lock table keyed by inode ID, recording which FDs hold read or write locks. Advisory locks are checked by cooperating callers at `read`/`write` time; the VFS records them but does not force them.
   - *Expected direction:* the candidate should know advisory versus mandatory locking and that Unix's default is advisory, a policy choice, not a missing feature.

7. **How do you make path resolution iterative rather than recursive, and why?**
   - **Answer**: Walk the path components in a loop carrying the current inode, resolving `.` and `..` as dirent lookups and symlinks by pushing the target's components onto the remaining walk. Iteration plus the `MAX_SYMLINKS` hop counter keeps deep paths and hostile symlinks from blowing the call stack.
   - *Expected direction:* the depth cap (40 per the requirements) is a policy inherited from Unix; the iterative walk is what makes the cap enforceable without recursion limits.

## Probes Worth Volunteering
- Hard links as the model's test: if `link` is a one-line dirent addition and `unlink` is a one-line count decrement, the inode/dirent split is right.
- FD cursors as session state: two opens of one file are two cursors over one inode, never two offsets on the inode.

## Mid vs Senior vs Staff
- **Mid** probes mechanics: mounting, rename, block storage, permissions checks.
- **Senior** probes lifetimes: unlink-while-open, FD isolation, lock ordering across directories.
- **Staff** probes the model's edges: what the inode/dirent split makes cheap (links, rename) and what it makes subtle (cycles through `..`, cross-mount resolution).

## Questions to Ask Back
- "Are permissions enforced or just stored?" The requirements say octal bitmask; enforcement against a uid/gid is the extension.
- "Is the data model block-based or contiguous?" Contiguous is the baseline; blocks are the named variant, and the difference shows up only at large-file scale.
- "Cross-language parity at what level?" Identical behavior on the operation list, including error cases, is the deliverable's bar.

## Cross-links
- [Problem Statement](./PROBLEM.md)
- [Design](./DESIGN.md)
