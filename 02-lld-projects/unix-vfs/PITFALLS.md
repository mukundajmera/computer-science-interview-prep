# Unix POSIX Virtual File System (VFS) - Common Pitfalls

## 1. Conflating File Identity and File Name
- **Signal**: The candidate stores the `name` or `path` directly inside the `File` or `Inode` object.
- **Root Cause**: Misunderstanding Unix file semantics where a file is merely a blob of data and metadata (Inode), and its "name" is just a pointer from a directory.
- **Mitigation**: Introduce a strict `Inode` vs `Directory Entry` model.
- **Validation**: Verify if the system can support Hard Links. If names are in the file object, hard links are impossible to model accurately.

## 2. Infinite Symlink Loops
- **Signal**: Path resolution crashes with a `StackOverflowError` or infinite loop timeout.
- **Root Cause**: Failing to track symlink hops during path traversal. E.g. `A -> B`, `B -> A`.
- **Mitigation**: Introduce a max depth counter (e.g., `symlinkCount`) during the `resolvePath` loop.
- **Validation**: Write tests with circular symlinks and ensure they raise an error rather than hanging.

## 3. Global File Cursors
- **Signal**: A single `offset` integer is stored on the `Inode` itself.
- **Root Cause**: Not understanding that multiple processes/threads can open the same file independently.
- **Mitigation**: Introduce a `FileDescriptor` abstraction that maintains the `offset` and `mode` for a specific session.
- **Validation**: Open the same file twice, read 5 bytes from FD1, and check if FD2 still reads from offset 0.

## 4. Freeing the Inode on unlink While FDs Are Open
- **Signal**: Data becomes garbage or reads fail for a process that had the file open when another unlinked it.
- **Root Cause**: Treating `linkCount` as the only lifetime reference. An open `FileDescriptor` is also a reference.
- **Mitigation**: Track open-FD references alongside `linkCount`; free the inode's data only when both are zero.
- **Validation**: Open a file, unlink it from another session, then read the full contents through the first FD; the data must be intact.

## 5. Treating `.` and `..` as String Surgery
- **Signal**: Path resolution manipulates the path string with split/join logic to handle `.` and `..`.
- **Root Cause**: Modeling them as text rather than as what they are in Unix: real directory entries.
- **Mitigation**: Every directory carries `.` (its own inode) and `..` (its parent's inode, or itself at root); resolution just follows dirents.
- **Validation**: Resolve `/a/b/../c/./d` to the same inode as `/a/c/d` without any string rewriting.

## 6. Permissions as Decoration
- **Signal**: `chmod` stores the octal mask but `read`/`write` never check it.
- **Root Cause**: Treating permissions as metadata to persist rather than a gate on operations.
- **Mitigation**: Check the FD's mode and the inode's permission bits at operation time, and define the enforcement scope explicitly (the requirements fix storage; enforcement against uid/gid is the extension).
- **Validation**: `chmod 000` a file, then attempt a read; the behavior must match whatever scope was declared.

## Pattern Across the Six
Each pitfall collapses a distinction Unix keeps: identity versus name, references versus names, session state versus file state, naming versus data. The whole design is the discipline of keeping those pairs separate.

## Interview Recovery Moves
- Caught storing names on inodes: do not patch; restate the split (inodes own data, dirents own names) and migrate the field, noting hard links as the reason.
- Caught on symlink loops: name the two defenses, the hop counter (`MAX_SYMLINKS=40`) and the iterative resolver, before writing code.
- Caught on cursors: move the offset to the descriptor and walk the two-open-reads test out loud.

## Cross-Links
- [Design](./DESIGN.md)
- [Follow-Ups](./FOLLOW-UPS.md)

## Beginner vs Staff
A beginner builds a tree of named file objects. A Staff candidate builds an inode table, a dirent layer, and a descriptor table, and can show which of the three each operation touches and why.
