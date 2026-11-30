# World-class backlog (batch 4): 2609 tasks, AT-255 to AT-2863

Plan only. Nothing here has been executed. Every task is PLANNED, not approved for execution. The list comes from a scripted audit of main (word counts, missing documents, locally stored or source-linked diagrams, version tracks and tests, section headings, problem-bank artifacts) plus proposed curriculum extensions checked against tracked paths. This is a bounded improvement plan, not a claim that a subject can ever be exhausted.

## Global rules
- Same rules as [../agent-task-backlog.md](../agent-task-backlog.md): fetch fresh `main`, one branch and one PR per task, one commit, never push to `main`, no force-push, Python 3.8-safe stdlib only, Java 11+ without libraries, original prose only, real check output in the PR body, no generated files left behind.
- PR body starts with `Agent backlog: AT-NNN` and uses the template in the older file. Planning text does not authorize a send, merge, deployment, purchase or new dependency.
- Touch only the task's allowed files. Hotspot files (`resources/CONTENT-UI-MAP.md`, root `README.md` counts, inventories, registry, `scripts/`, `.github/workflows/`) are edited only by W0 tooling tasks and W9 sync tasks.

## How the sequence avoids conflicts
- Execution order: W0, then W1/checkpoint, W2/checkpoint, through W8/checkpoint, then W10 final audits. W9 is the name of the eight interleaved checkpoint tasks, not a deferred last batch. Every checkpoint waits for every task in its source wave; every next-wave task waits for that checkpoint.
- W0 tooling and W8 portal edits are serialized because tests and shared components overlap. Other lanes can run in parallel only when file ownership is disjoint. A lane is one folder or file group (for example one unit's documents, or one unit's Python track). Tasks in the same lane are chained with `depends_on`, so two tasks never edit the same file at the same time.
- Foundations first: W0 builds the checkers that later tasks use as acceptance checks. Mechanical fixes (W1) come before additions (W2) and depth (W3) so heading changes do not collide with rewrites. Code (W4) follows docs because docs name the weaknesses code must fix.
- W9 checkpoints serialize shared counts and inventories, one after each wave. Their checks run on the integrated tree so provisional catalog changes cannot be mistaken for a green repository.

## Waves
| Wave | What | Tasks |
|---|---|---|
| W0 | Tooling and checkers | 22 |
| W1 | Heading consistency | 190 |
| W2 | Missing artifacts and diagrams | 164 |
| W3 | Depth content | 612 |
| W4 | Code tracks and tests | 459 |
| W5 | Practice assets | 81 |
| W6 | New topics | 757 |
| W7 | Case studies and resources | 278 |
| W8 | Portal | 26 |
| W9 | Hotspot sync | 8 |
| W10 | Final audits | 12 |

Start with the [execution sequence](SEQUENCE.md), [area index](INDEX.md) and [audit evidence and limits](AUDIT.md). The [machine-readable manifest](tasks.json) has the same tasks and explicit dependency IDs; run `python3 docs/backlog/world-class/validate.py` to check it.

## Limits of this audit
- Word counts and heading checks measure size and shape, not accuracy. Each depth task still needs a human-quality review of the facts it adds.
- W6 entries propose dedicated modules. An existing lesson may cover part of the subject under another name. The first acceptance step is an overlap check: consolidate into that lesson rather than create a duplicate; update the plan before execution if file scope must change.
- Question counts use the observed Question/Card/Front heading formats; counts are baseline signals, not quality grades. Keep question-only flashcard decks separate from answer keys.
