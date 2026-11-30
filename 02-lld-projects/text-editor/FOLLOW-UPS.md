# Text Editor - Follow-Up Questions

## Follow-up questions
1. **How would you handle a file that is 10GB in size?**
   - Shift from a `LineBuffer` (List of strings) to a `Piece Table` or a `Rope` data structure. Loading the file into memory isn't feasible, so a Piece Table reading via a file pointer, storing only edits in memory, is necessary.
   - *Expected direction:* the piece table keeps the original file immutable and stores edits as pieces pointing into the original or an append buffer; inserts become O(pieces), not O(file).

2. **How would you implement continuous typing without creating a command per character?**
   - Implement command merging / debouncing. If the last command on the undo stack is an `InsertTextCommand` occurring at the exact cursor position immediately after the previous one, merge the string rather than pushing a new command.
   - *Expected direction:* merging needs a break rule: typing merges, but a cursor move, a pause, or a different command ends the run, so undo removes a word-or-burst, not a novel.

3. **How would you add syntax highlighting?**
   - Implement a background tokenization service. As the buffer changes, send events (Observer pattern) to the highlighter to re-evaluate the changed lines.
   - *Expected direction:* highlighting must never block the edit path; stale highlights for a frame are acceptable, stale text is not.

4. **How would you support multiple cursors or selections?**
   - Model the cursor as a list of ranges rather than a single position. Each edit command applies to every range, with positions adjusted by earlier edits in the same batch. Undo treats the whole multi-cursor batch as one command.
   - *Expected direction:* batching is the subtlety: one undo must reverse all cursors' edits together, or the user undoes half an action.

5. **How would you add search and replace across the file?**
   - Search scans the buffer linearly (or via an index for large files). Replace-all constructs a single composite command wrapping every individual replacement, so one undo restores the entire pre-replace-all state.
   - *Expected direction:* the composite-command trick is the same answer as multi-cursor batching: history granularity is a user-facing decision, not an implementation detail.

## Variants and extensions
- **Collaborative Editing:** If multiple users are editing the same document over a network. Requires shifting from standard Command patterns to Operational Transformation (OT) or Conflict-free Replicated Data Types (CRDTs).
- **Persistent Disk Checkpointing:** Periodically writing the buffer to disk in the background, recovering from crashes using an append-only transaction log of commands.

## Interviewer probes to prepare
- "If I do `undo()`, `undo()`, then `insert()`, what happens to the two undone commands?"
  - *Direction:* the redo stack is cleared the moment the new command executes; both undone commands are permanently unreachable. This is the design's one sharp edge and it should be answered without hesitation.
- "What is the Big-O time complexity of inserting a line at the very beginning of your buffer?"
  - *Direction:* O(n) for a List-backed buffer because every subsequent line shifts; this is exactly the limitation that motivates Piece Tables and Ropes in question 1.

## Mid vs Senior vs Staff
- **Mid** probes features: merging, highlighting, search and replace.
- **Senior** probes history semantics: composite commands, multi-cursor batching, redo invalidation.
- **Staff** probes the data-structure ceiling: when List becomes Rope, when Command becomes OT/CRDT, and what each transition costs.

## Probes Worth Volunteering
- History granularity is UX: a command is "one thing the user thinks they did", which is why merging and composites exist.
- The redo-clearing rule: new edits kill redo futures; answer the probe before it is asked.

## Questions to Ask Back
- "Single user or collaborative?" Collaboration invalidates the Command-pattern undo model entirely; it changes the foundation, not the feature list.
- "How large are the files?" The answer selects the buffer structure before any code exists.

## Extension Interactions Worth Naming
- Command merging plus composites: a replace-all composite must not merge with the typing run that preceded it; composite boundaries always break merge runs.
- Piece table plus undo: commands now record piece-table mutations, which are cheaper to invert than line shifts; the undo model survives the buffer upgrade unchanged.
- Highlighting plus large files: tokenization must be incremental (re-lex changed regions only), or the 10GB answer collapses under its own observer events.

## Beginner vs Staff
A beginner adds each feature as a method. A Staff candidate first asks which layer the feature touches (buffer structure, command granularity, history semantics) and shows it arriving at that layer without leaking into the others.
