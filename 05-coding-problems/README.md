# 💻 Coding Problems
Algorithm patterns and coding problems commonly asked in system design interviews.

## 📖 Overview
While system design interviews focus on architecture, many companies also include a coding round. This section covers algorithm patterns that complement system design knowledge.

## 📚 17 Algorithm Patterns
| Pattern | Key Concept | Common Problems | Status |
|---------|-------------|-----------------|--------|
| 1. Two Pointers | Linear traversal with two references | [Two Pointers](./two-pointers/README.md) | ✅ Available |
| 2. Sliding Window | Fixed/variable window over data | [Sliding Window](./sliding-window/README.md) | ✅ Available |
| 3. Binary Search | Ordered search spaces and monotonic predicates | [Binary Search](./binary-search/README.md) | ✅ Available |
| 4. BFS/DFS | Graph/tree/grid traversal | [BFS/DFS](./bfs-dfs/README.md) | ✅ Available |
| 5. Dynamic Programming | State, transition, and optimal substructure | [Dynamic Programming](./dynamic-programming/README.md) | ✅ Available |
| 6. Greedy | Proven local choices with exchange/boundary proofs | [Greedy](./greedy/README.md) | ✅ Available |
| 7. Backtracking | Decision-tree search with pruning | [Backtracking](./backtracking/README.md) | ✅ Available |
| 8. Heap/Priority Queue | Priority-ordered retrieval and bounded ranking | [Heap/Priority Queue](./heap-priority-queue/README.md) | ✅ Available |
| 9. Trie | Prefix-based dictionary and suggestion indexes | [Trie](./trie/README.md) | ✅ Available |
| 10. Union-Find | Disjoint-set connectivity and grouping | [Union-Find](./union-find/README.md) | ✅ Available |
| 11. Linked List | Pointer manipulation and traversal | Linked List | 🔜 Coming Soon |
| 12. Tree | Hierarchical data representation | Tree | 🔜 Coming Soon |
| 13. Graph | Nodes and edges relationships | Graph | 🔜 Coming Soon |
| 14. Stack | LIFO data structure | Stack | 🔜 Coming Soon |
| 15. Hash Map | Key-value pairings for O(1) lookup | Hash Map | 🔜 Coming Soon |
| 16. Matrix | 2D array traversal | Matrix | 🔜 Coming Soon |
| 17. Math/Geometry | Mathematical logic and shapes | Math/Geometry | 🔜 Coming Soon |


## 🗂️ Folder Guide: Code Track vs Reading Notes

This section uses two parallel layouts. Use the numbered folders when you want to write and run code (Java/Python with tests), and the un-numbered folders when you want to read pattern explanations and worked walkthroughs first; most people read the notes, then do the matching code track.

### Numbered folders: code track (17)

| Folder | Pattern | Contents |
|--------|---------|----------|
| [01-two-pointers](./01-two-pointers/) | Two Pointers | `PROBLEMS.md`, `java/`, `python/` |
| [02-sliding-window](./02-sliding-window/) | Sliding Window | `PROBLEMS.md`, `java/`, `python/` |
| [03-intervals](./03-intervals/) | Intervals | `PROBLEMS.md`, `java/`, `python/` |
| [04-stacks](./04-stacks/) | Stacks | `PROBLEMS.md`, `java/`, `python/` |
| [05-linked-list](./05-linked-list/) | Linked List | `PROBLEMS.md`, `java/`, `python/` |
| [06-binary-search](./06-binary-search/) | Binary Search | `PROBLEMS.md`, `java/`, `python/` |
| [07-heap](./07-heap/) | Heap/Priority Queue | `PROBLEMS.md`, `java/`, `python/` |
| [08-dfs](./08-dfs/) | DFS | `PROBLEMS.md`, `java/`, `python/` |
| [09-bfs](./09-bfs/) | BFS | `PROBLEMS.md`, `java/`, `python/` |
| [10-backtracking](./10-backtracking/) | Backtracking | `PROBLEMS.md`, `java/`, `python/` |
| [11-graphs](./11-graphs/) | Graphs | `PROBLEMS.md`, `java/`, `python/` |
| [12-dynamic-programming](./12-dynamic-programming/) | Dynamic Programming | `PROBLEMS.md`, `java/`, `python/` |
| [13-greedy](./13-greedy/) | Greedy | `PROBLEMS.md`, `java/`, `python/` |
| [14-trie](./14-trie/) | Trie | `PROBLEMS.md`, `java/`, `python/` |
| [15-prefix-sum](./15-prefix-sum/) | Prefix Sum | `PROBLEMS.md`, `java/`, `python/` |
| [16-matrices](./16-matrices/) | Matrices | `PROBLEMS.md`, `java/`, `python/` |
| [17-union-find](./17-union-find/) | Union-Find | `PROBLEMS.md`, `java/`, `python/` |

### Un-numbered folders: reading notes (10)

| Folder | Pattern | Contents |
|--------|---------|----------|
| [two-pointers](./two-pointers/) | Two Pointers | Markdown notes: overview + per-problem walkthroughs |
| [sliding-window](./sliding-window/) | Sliding Window | Markdown notes: overview + per-problem walkthroughs |
| [binary-search](./binary-search/) | Binary Search | Markdown notes: overview + per-problem walkthroughs |
| [bfs-dfs](./bfs-dfs/) | BFS/DFS | Markdown notes: overview + per-problem walkthroughs |
| [dynamic-programming](./dynamic-programming/) | Dynamic Programming | Markdown notes: overview + per-problem walkthroughs |
| [greedy](./greedy/) | Greedy | Markdown notes: overview + per-problem walkthroughs |
| [backtracking](./backtracking/) | Backtracking | Markdown notes: overview + per-problem walkthroughs |
| [heap-priority-queue](./heap-priority-queue/) | Heap/Priority Queue | Markdown notes: overview + per-problem walkthroughs |
| [trie](./trie/) | Trie | Markdown notes: overview + per-problem walkthroughs |
| [union-find](./union-find/) | Union-Find | Markdown notes: overview + per-problem walkthroughs |

### Special folder

| Folder | Kind | Contents |
|--------|------|----------|
| [problem-bank](./problem-bank/) | Canonical problem bank | Deduplicated `lc-NNNN-*` folders with Java/Python solution ladders and generated drivers |

### Not yet delivered

Reading-notes folders for Linked List, Stack, Matrix, Tree, Graph, Hash Map, and Math/Geometry are still 🔜 (see the pattern table above); where a numbered code-track folder already exists for the topic, use it directly.

## 📅 2-Week Plan
- **Week 1 (Foundation):** Two Pointers, Sliding Window, Binary Search, Linked List, Tree, Hash Map, Stack, Math/Geometry
- **Week 2 (Advanced):** BFS/DFS, Dynamic Programming, Greedy, Backtracking, Heap/Priority Queue, Trie, Union-Find, Graph, Matrix

## 🧩 Canonical Problem Bank
- [Problem Bank](./problem-bank/README.md) - Deduplicated canonical folders for LeetCode-aligned problems with Java/Python solution ladders and generated drivers
- [Implementation Plan](./problem-bank/IMPLEMENTATION-PLAN.md) - Wave plan for completing Top Interview 150, Grind, and NeetCode-aligned coverage

## 🎯 Prioritized Practice
- [Top Coding Practice Ladder](./TOP-20.md) - Curated internal practice order with difficulty, core insight, system-design transfer, time targets, and Wave 3 extension rows

## 🧭 Coding to System Design Transfer
- [Pattern to System Design Map](./PATTERN-SD-MAP.md) - Maps coding patterns to production design uses, related repo examples, and interview signals
