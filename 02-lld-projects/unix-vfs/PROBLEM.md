# Unix POSIX Virtual File System (VFS) - Problem Statement

## Problem
Design and implement an in-memory Unix POSIX Virtual File System (VFS) that accurately models core concepts of a POSIX filesystem. The VFS should provide mechanisms for managing files, directories, links, and access.

## Requirements
1. **Inodes & Inode Table**: Represent files and directories using Inodes which store metadata (type, permissions, link count, data size/pointers). The VFS must maintain an Inode table.
2. **Directory Entries (dirent)**: Directories should map names to Inode IDs, conceptually modeling `.`, `..`, and child entries.
3. **Hard Links**: Multiple directory entries can point to the same Inode. An Inode should maintain a reference count (`linkCount`). It is freed only when its reference count drops to 0.
4. **Symbolic Links**: A special file type that stores the target path. Support resolving symbolic links, with cycle detection limiting resolution to a maximum depth (e.g., `MAX_SYMLINKS=40`).
5. **Unix Octal Permissions**: Files and directories must have POSIX-style permissions represented as an octal bitmask (e.g., `0755`).
6. **File Descriptors**: Introduce `FileDescriptor` objects to track independent cursors (seek, read, write offsets) when opening files.

## Deliverables
- A working implementation providing operations like `mkdir`, `create`, `link`, `symlink`, `unlink`, `open`, `read`, `write`, `lseek`, `chmod`, and `stat`.
- Cross-language parity (Java/Python).
- Tests enforcing correct reference counting, symlink cycles, file descriptors cursors, and permissions.

## Why This Is Hard
- The model has three separate namespaces that interviews love to merge: inodes (identity and data), dirents (names), and file descriptors (sessions). Every classic bug comes from collapsing one of those seams.
- Lifetime is two-dimensional: an inode dies only when both its link count and its open-descriptor count reach zero, and the unlink-while-open case is where most designs silently fail.
- Path resolution looks like string handling and is actually graph traversal, with cycles (symlinks, `..`) that must be bounded rather than assumed away.

## Clarifications to Ask First
- Hard links required, symlinks required, or both? (Both, per the requirements; they stress opposite sides of the model.)
- Are permissions enforced at operation time or just stored? (Stored as octal per the requirements; enforcement scope should be declared.)
- What happens on unlink-while-open? (Unix semantics: the inode survives until the last close.)
- In-memory only? (Yes; block-based storage is a named extension, not the baseline.)

## End-to-End Scenario
1. `mkdir /a` allocates a directory inode with dirents `.` (itself) and `..` (root).
2. `create /a/f` allocates a file inode and adds dirent `f` in `/a` pointing at it; `linkCount` is 1.
3. `link /a/f /b/g` adds dirent `g` in `/b` pointing at the same inode; `linkCount` becomes 2, and no data is copied.
4. `open /a/f` returns a `FileDescriptor` with its own offset; a second `open` returns an independent cursor over the same inode.
5. `unlink /a/f` removes dirent `f` and drops `linkCount` to 1; the open FD keeps reading valid data.
6. `unlink /b/g` drops `linkCount` to 0, but the inode's data is freed only when the last FD closes.

## Design Constraints
- In-memory only: file data lives in byte storage owned by the inode; no disk, no external libraries.
- Symlink resolution is depth-capped (`MAX_SYMLINKS=40`) so hostile cycles fail fast instead of hanging.
- Cross-language parity: Java and Python implementations must agree on operation behavior, including error cases.
- Deterministic tests pin the tricky semantics: reference counting, symlink cycles, independent cursors, permissions.

## Out of Scope
- Block-based allocation with indirect pointers (named extension).
- uid/gid-based permission enforcement beyond storing and checking the octal mask (named extension).
- Journaling, crash recovery, or persistence of any kind.

## How to Frame the Answer
Draw the three layers first: inode table, dirent maps, descriptor table. Then walk one hard link and one unlink-while-open across the drawing. If those two flows are clean, every other operation is routine.
