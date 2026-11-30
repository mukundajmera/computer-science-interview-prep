# Text Editor - Interview Scoring Rubric

## Scoring Dimensions

| Dimension | Weight | Strong signal |
|-----------|--------|---------------|
| **Domain Modeling** | 25% | Clearly separates the text buffer, the history stacks, and the command objects. Understands the limitations of List vs Rope. |
| **Requirements** | 20% | Successfully implements all required operations (Insert, Delete, Copy, Paste, Undo, Redo). |
| **Correctness** | 25% | Correctly handles 1-indexed (or 0-indexed) boundaries, cleanly deals with edge cases (pasting on an empty buffer, undoing past history). |
| **Extensibility** | 15% | The Command pattern is cleanly applied so that adding a new action (e.g., DeleteRange) requires only a new Command class. |
| **Code Quality** | 15% | Uses appropriate naming, handles invalid line numbers gracefully (exceptions or safe clamps), small focused methods. |

## Performance bands

- **1 - Strong No Hire**: Fails to implement undo/redo. Merges UI, logic, and history into a single God class.
- **2 - No Hire**: Implements undo by saving full copies of the buffer on every edit. Fails basic bounds checking.
- **3 - Leaning Hire**: Implements the Command pattern. Has minor indexing bugs or messy bounds checking. Requires hints to separate history from the buffer.
- **4 - Hire**: Clean Command pattern implementation. Gracefully handles boundary conditions. Good understanding of List vs other buffer structures.
- **5 - Strong Hire**: Excellent separation of concerns. Actively discusses data structure tradeoffs for the buffer (Gap Buffer, Piece Table, Rope) even while implementing the simpler List.

## Cross-links
* [Problem Statement](PROBLEM.md)
* [Design](DESIGN.md)

## Weak vs Strong by Dimension
- **Domain modeling:** weak answers put undo logic inside the buffer; strong answers draw three layers (buffer, commands, history) and can say what each refuses to know about the others.
- **Requirements:** weak answers demo insert and undo; strong answers enumerate all six operations and their preconditions before coding.
- **Correctness:** weak answers discover indexing bugs in testing; strong answers pick the indexing convention up front, put bounds handling at the buffer boundary, and name the redo-clearing rule.
- **Extensibility:** weak answers add methods to the editor; strong answers add command classes, and the editor does not change.
- **Code quality:** weak answers clamp or throw inconsistently per call site; strong answers choose one policy and centralize it.

## Red Flags
- Undo implemented as full-buffer snapshots (the No Hire band names this explicitly).
- A redo stack that survives new edits.
- `DeleteLineCommand` that cannot restore the deleted text.
- Bounds checks duplicated across commands instead of owned by the buffer.
- History manager that inspects command internals.

## Mid-Interview Probes
- "Undo, undo, insert: what is redoable now?" Strong answer: nothing; the redo stack cleared on the new execution, stated instantly.
- "What does `DeleteRangeCommand` need to remember?" Every deleted line and its original position; the undo must restore the exact prior layout.
- "Where does this design break at 10GB?" The List buffer's O(n) shifts; strong answers pivot to Piece Table or Rope without being led there.

## Anchoring a Score
Domain modeling is the structural gate: the band descriptors define No Hire by the God class and snapshot undo. Correctness is the polish gate: candidates separated from 4 to 5 usually differ only in whether boundary behavior was designed or discovered.

## Evidence to Ask For
- The line that clears the redo stack, and a spoken defense of it.
- One command's `undo()` showing the exact state it restores.
- The single place where invalid line numbers are handled.

## Common Borderline Calls
- Snapshot-based undo on a small buffer with a clear migration path to commands: better than broken commands, worse than working ones; seat at 2-3 and probe the migration.
- Merging debounce described but not built: credit it under extensibility discussion, not under requirements.

Rubric weights and bands are rubric artifacts that steer the evaluation conversation, not factual claims about the code.

## Beginner vs Staff
A beginner makes undo work. A Staff candidate makes history semantics a product decision (what is one undoable action, when do redo futures die), and treats the buffer's data structure as a scaling decision deferred behind a clean seam.
