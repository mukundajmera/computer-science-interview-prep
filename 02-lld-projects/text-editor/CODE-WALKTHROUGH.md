# Text Editor - Code Walkthrough

## Buffer Mutation Lifecycle
When a user wants to insert text:
1. `TextEditor.insert(lineNum, text)` is called.
2. The editor creates an `InsertLineCommand`, passing it the reference to the `TextBuffer`, the line number, and the text.
3. The command is sent to `HistoryManager.execute(command)`.
4. The history manager clears its redo stack, executes the command, and pushes it onto the undo stack.
5. Inside `InsertLineCommand.execute()`, it calls `buffer.insert(lineNum, text)`.

## History Stack Mechanics
The `HistoryManager` uses two stacks: `undoStack` and `redoStack`.
- **Executing a new command**: The `redoStack` is entirely cleared. The command executes, then is pushed to the `undoStack`.
- **Undo**: Pops a command from the `undoStack`, calls `command.undo()`, and pushes the command to the `redoStack`.
- **Redo**: Pops a command from the `redoStack`, calls `command.execute()`, and pushes the command to the `undoStack`.

## Class Responsibility Mapping
- `LineBuffer`: Solely responsible for maintaining the state of the text lines and handling array manipulations (shifting lines up/down).
- `InsertLineCommand` / `DeleteLineCommand` / `DeleteRangeCommand` / `PasteCommand`: Each is responsible for knowing exactly how to reverse itself. For example, `DeleteLineCommand` remembers the exact string that was deleted so that its `undo()` method can call `buffer.insert()` with that specific string.
- `HistoryManager`: Ignorant of text formatting or buffer state; solely responsible for the stack state transitions.

## Class Map
| Class | Role | Watch for |
| --- | --- | --- |
| `TextEditor` | Facade the UI calls | It builds commands; it never mutates the buffer directly. |
| `LineBuffer` | The text state | Line shifting costs O(n) per structural edit; that is the known List limitation. |
| `InsertLineCommand` and siblings | Reversible mutations | Each carries exactly the data its `undo()` needs, nothing more. |
| `HistoryManager` | Undo/redo stacks | The redo-clearing rule on new execution; it is the most-forgotten line in the design. |

## End-to-End Trace: Edit, Undo, Edit
1. Insert "a" at line 1: `InsertLineCommand` runs, lands on the undo stack, redo stack stays empty.
2. Insert "b" at line 2: same path; undo stack holds [insert-a, insert-b].
3. `undo()`: insert-b pops, its `undo()` removes line 2, and it moves to the redo stack.
4. Insert "c" at line 2: the redo stack is **cleared** (insert-b's redo is now impossible), insert-c executes and lands on the undo stack.
5. History is now [insert-a, insert-c]; the abandoned branch (insert-b) is gone for good.

## Invariants to Verify While Reading
- A new edit always empties the redo stack; stale redo futures never survive a branch.
- Every command's `undo()` restores the buffer to the exact prior state, including line positions.
- The buffer knows nothing about history; the history knows nothing about text.
- Bounds are handled at the buffer boundary (exceptions or clamps), not scattered across commands.

## Reading Order
`LineBuffer` first (the state being mutated), then one command pair (`InsertLineCommand` and `DeleteLineCommand`) to see the reversibility contract, then `HistoryManager` for the stack transitions, then the facade to see how little it does.

## Pacing for a Verbal Walkthrough
Spend the time on the Edit-Undo-Edit trace and the redo-clearing rule; they carry the design's one subtle decision. The class map gets a sentence per row: this design is ordinary Command pattern, executed cleanly, and its quality lives in the boundaries between the three layers.

## Beginner vs Staff
A beginner walks the classes. A Staff candidate walks the trace, names the redo-clearing rule unprompted, and says where the List buffer's O(n) shifts would force a Rope or Piece Table.
