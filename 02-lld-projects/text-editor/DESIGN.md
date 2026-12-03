# Text Editor - Design

## Cross-links
* [Problem Statement](PROBLEM.md)
* [Approach](APPROACH.md)
* [Rubric](RUBRIC.md)
* [Pitfalls](PITFALLS.md)
* [Follow-ups](FOLLOW-UPS.md)

## System Architecture

The architecture relies on the Command Pattern to separate the editor logic from action execution and reversal.

```mermaid
classDiagram
    class TextEditor {
        -TextBuffer buffer
        -Clipboard clipboard
        -HistoryManager historyManager
        +insert(lineNum, text)
        +delete(lineNum)
        +deleteRange(start, end)
        +copy(start, end)
        +paste(lineNum)
        +display()
        +displayRange(start, end)
        +undo()
        +redo()
    }

    class TextBuffer {
        <<interface>>
        +insert(lineNum, text)
        +delete(lineNum) String
        +deleteRange(start, end) List~String~
        +getLine(lineNum) String
        +getRange(start, end) List~String~
        +getAll() List~String~
    }

    class LineBuffer {
        -List~String~ lines
    }

    class Clipboard {
        -List~String~ content
        +setContent(content)
        +getContent() List~String~
    }

    class HistoryManager {
        -Stack~EditorCommand~ undoStack
        -Stack~EditorCommand~ redoStack
        +execute(Command)
        +undo()
        +redo()
    }

    class EditorCommand {
        <<interface>>
        +execute()
        +undo()
    }

    TextBuffer <|.. LineBuffer
    TextEditor --> TextBuffer
    TextEditor --> Clipboard
    TextEditor --> HistoryManager
    HistoryManager o-- EditorCommand
```

### Components and responsibilities
- `TextEditor` is the facade: it builds a command for each mutating call and hands it to the `HistoryManager`; read-only calls such as `copy` and `display` bypass history entirely.
- `TextBuffer` is the storage interface and `LineBuffer` implements it with a list of strings. The public API is 1-indexed; internally the buffer converts to 0-indexed, clamps ranges, and pads empty lines when inserting past the end (Java v1 `LineBuffer.insert`).
- `Clipboard` holds the last copied range as a list of lines.
- `HistoryManager` owns the undo and redo stacks and the one rule everyone forgets: executing a new command clears the redo stack (v1, both languages).
- Each command object carries exactly the data its `undo()` needs. In v1 that is a delta: a delete command remembers the deleted lines, an insert command remembers where and what it inserted.

### Data flow and history mechanics
A mutating call becomes a command; `HistoryManager.execute` runs it, pushes it on the undo stack and clears redo. `undo()` pops the command, reverses it and moves it to the redo stack; `redo()` does the mirror image. v2 adds recording: while recording is on, executed commands accumulate in a list and stopping wraps them in one `MacroCommand` whose `undo()` reverses the list in reverse order (Java v2 `MacroCommand`, Python v2 `commands.py`). Undo and redo are blocked mid-recording in both languages.

### Version split to name
v1 stores deltas, so history memory is proportional to edit size, not document size. v2 switches to full snapshots: every command (Insert, Delete, Replace) saves an `EditorMemento` of the whole buffer before mutating, in both languages, and the `HistoryManager` gains a capacity limit (Java takes `limit` in the constructor and drops the oldest entry past it; Python defaults to 100). v3 drops history entirely and focuses on the buffer: a `GapBuffer` with a movable gap, O(1) edits at the cursor and capacity doubling on overflow.

## Sequence Diagram: Editing and Undo

```mermaid
sequenceDiagram
    actor User
    participant Editor as TextEditor
    participant Hist as HistoryManager
    participant Cmd as InsertLineCommand
    participant Buf as LineBuffer

    User->>Editor: insert(2, "Hello")
    Editor->>Cmd: new InsertLineCommand(Buf, 2, "Hello")
    Editor->>Hist: execute(Cmd)
    Hist->>Cmd: execute()
    Cmd->>Buf: insert(2, "Hello")
    Hist->>Hist: push to undoStack
    Hist-->>Editor: done
    Editor-->>User: success

    User->>Editor: undo()
    Editor->>Hist: undo()
    Hist->>Hist: pop Cmd from undoStack
    Hist->>Cmd: undo()
    Cmd->>Buf: delete(2)
    Hist->>Hist: push to redoStack
    Hist-->>Editor: done
    Editor-->>User: undone
```

## Storage Tradeoffs
- A `List<String>` representation (LineBuffer) means inserting at the beginning of a 10,000-line file takes O(N) list shifts. However, standard Python/Java lists are dynamically sized arrays, making shifts relatively fast via memmove.
- For massive files, a LinkedList might seem better for O(1) insertions, but fetching line N takes O(N). A Balanced Tree (Rope) is optimal for large-scale production editors.

### Scaling, failure handling and worked numbers
The gap buffer's amortized cost is easy to show: starting at capacity 4, eight inserts at the cursor write 8 slots and trigger one doubling that copies 4, so 12 slot writes for 8 inserts, about 1.5 per insert. A line insert at the top of a 10,000-line `LineBuffer` shifts all 10,000 entries. Failure handling sits at the buffer boundary: deleting a missing line returns `null`/`None`, ranges are clamped, and inserting before line 1 is clamped to the start, so commands never see an invalid index.
