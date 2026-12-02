# Design

## Counter Contract
- **Non-Atomic Concurrent Sum:** In striped implementations (`v2` and `v3`), a concurrent sum is not an atomic snapshot. It is unsuitable for strict quota limits.
- **Quiescence:** A completed fixed update set sums exactly after quiescence.
- **Local State:** This design preserves local state (not a network-distributed counter contract). Overflow, negative-update policies, and shard lifecycles adhere strictly to this local constraint.

## Architecture

The system consists of a `Counter` class that manages access to underlying `Cell` objects.

```mermaid
classDiagram
    class Counter {
        +increment()
        +increment(x)
        +get()
    }
    class Cell {
        +value: long
        +lock: Lock
    }
    Counter "1" *-- "many" Cell : contains
```

### Components and data model

`Counter` holds a `base` value, a `cells` array that starts empty, and a `cells_busy` lock that guards allocation and resize. Each `Cell` holds a partial sum and its own lock. `increment(x)` first tries the base; only a failed attempt (in v3 a `tryLock`-style non-blocking acquire on a lock, not a hardware CAS) pushes the thread toward the cells. A thread picks its cell as its probe value modulo the array length, and moves its probe with a xor-shift when a cell is contended. The array starts at 2 slots and doubles while `n < NCPU`, so memory is bounded by the CPU count (v3 raises `NCPU` to 4 on a one-CPU machine, a test allowance in `counter.py`).

### Worked numbers

With 8 CPUs the array can grow 2, 4, 8 and stop. Suppose 4 threads each apply 1,000 increments of 1 and updates then stop: base plus the cell sums must be exactly 4,000. A `get()` during the updates may read a cell before a later increment lands, so it can return less than the final 4,000; that is the non-atomic sum in the contract above.

### Comparing the versions

In `python/v2-extended/counter.py` the cell count is fixed (`num_cells=4` by default) and a thread's cell is its `threading.get_ident()` value modulo that count. With 8 busy threads and 4 cells, at least two threads share a cell on average, so contention is cut but not removed. v3 avoids paying for cells at all while the base is uncontended, and grows the array only after a collision. The cost is more code: the `_long_accumulate` loop in v3 has separate branches for creating a cell, retrying, and resizing.

### Failure handling and trade-offs

`get()` takes each cell's lock in turn, so it is O(cells) and not a snapshot. A reader that needs a strict quota cannot use it. Striping buys write throughput at the cost of read cost and a bounded amount of extra memory (one `Cell` per slot).

## Flow for v3-optimized

```mermaid
flowchart TD
    Start[Thread calls increment] --> TryBase{Try CAS on Base?}
    TryBase -- Success --> End[Done]
    TryBase -- Contended --> CheckCells{Cells initialized?}
    
    CheckCells -- No --> InitCells[Allocate Cells]
    InitCells --> Hash[Hash Thread Probe to Cell]
    
    CheckCells -- Yes --> Hash
    
    Hash --> TryCell{Try CAS on Cell?}
    TryCell -- Success --> End
    TryCell -- Contended --> ResizeOrRehash[Resize Cells or Rehash Probe]
    ResizeOrRehash --> Hash
```
