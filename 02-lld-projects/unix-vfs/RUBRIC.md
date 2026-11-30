# Unix POSIX Virtual File System (VFS) - Interview Scoring Rubric

## Scoring rubric

| Dimension | Weight | Strong signal |
| :--- | :--- | :--- |
| **Data Modeling** | 25% | Clearly separates `Inode` (storage/metadata) from `dirent` (naming/hierarchy) and `FileDescriptor` (session state). |
| **Path Resolution** | 25% | Implements robust path traversal that correctly handles both files and directories, and resolves symbolic links while tracking cycle depth. |
| **Memory Management** | 20% | Accurately models reference counting for hard links, only "freeing" the inode when `linkCount == 0`. |
| **I/O Abstractions** | 20% | Uses `FileDescriptor` cursors effectively to isolate reads and writes from concurrent opens. Implements lseek cleanly. |
| **Code Structure** | 10% | Clean, object-oriented code, good encapsulation of internal maps, and clear API boundaries for the VFS operations. |

## Performance bands

- **Strong Hire**: Implements all POSIX semantics (hard links, symlink cycle detection, FD offsets) cleanly.
- **Hire**: Implements inodes and path traversal but might struggle with symlink cycles or FD isolation.
- **No Hire**: Combines file naming and file data into a single object, failing to support hard links. Fails to implement independent cursors.

## Cross-links
- [Problem Statement](./PROBLEM.md)
- [Design](./DESIGN.md)

## Weak vs Strong by Dimension
- **Data modeling:** weak answers hang names on file objects; strong answers draw the three-layer split (inode table, dirents, descriptors) before writing a class.
- **Path resolution:** weak answers split strings; strong answers walk dirents, treat `.` and `..` as real entries, and cap symlink hops.
- **Memory management:** weak answers free on `unlink`; strong answers free when `linkCount` and open-FD references both reach zero.
- **I/O abstractions:** weak answers put one offset on the file; strong answers put offsets on descriptors and can narrate the two-open test.
- **Code structure:** weak answers expose internal maps; strong answers keep the VFS API (mkdir, create, link, symlink, unlink, open, read, write, lseek, chmod, stat) as the only door.

## Red Flags
- A `name` field on the inode.
- String manipulation to resolve `..`.
- `unlink` deleting data regardless of open handles.
- One shared cursor per file.
- Symlink resolution with no depth bound.

## Mid-Interview Probes
- "I unlink a file you have open. What do you read?" Strong answer: the full original contents, because the FD pins the inode.
- "Make `/a/b/../c` resolve." Strong answer follows dirents, no string surgery, and explains why `..` at the root is the root.
- "A links to B, B links to A." Strong answer: resolution fails at the depth cap with an error, not a hang.

## Anchoring a Score
Data modeling is the gate: the No-Hire band is literally defined by merging name and data. Once the three-layer split exists, the remaining dimensions measure how completely the candidate exploits it (links, cycles, cursors) rather than whether they can repair it.

## Evidence to Ask For
- The unlink-while-open trace, narrated with both counters visible.
- The resolution loop for a path containing a symlink, with the hop counter in view.
- The two-open independent-cursor test, run or described line by line.

## Common Borderline Calls
- Correct inode/dirent split but string-based `..` handling: the model is right and the traversal betrays it; seat at Hire, probe for why.
- Symlink depth cap present but recursive resolution: correct behavior, fragile mechanism; note the stack-depth risk.

Rubric weights and bands are rubric artifacts that steer the evaluation conversation, not factual claims about the code.

## Beginner vs Staff
A beginner implements a folder tree with file contents inside. A Staff candidate implements Unix: identity, naming, and sessions as three separate structures, with lifetime rules where they meet.
