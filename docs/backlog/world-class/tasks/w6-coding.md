# W6: New topics (coding)

36 tasks, first ID AT-2509, last ID AT-2544 (checkpoints may be interleaved). Global rules and the PR template are in [../README.md](../README.md). Each task is one branch, one commit and one PR; touch only the listed files.

### AT-2509: New coding pattern folder 01-prefix-sum-and-difference-arrays: README and PROBLEMS

- id: AT-2509
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2509-new-coding-pattern-folder-01-prefix-sum-and-differ`
- allowed files: `05-coding-problems/01-prefix-sum-and-difference-arrays/README.md`; `05-coding-problems/01-prefix-sum-and-difference-arrays/PROBLEMS.md`
- goal: Pattern guide with recognition signals and a ten-problem ladder.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New coding pattern folder 01-prefix-sum-and-difference-arrays: README `

### AT-2510: New coding pattern 01-prefix-sum-and-difference-arrays: three reference problems with Java and Python

- id: AT-2510
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2510-new-coding-pattern-01-prefix-sum-and-difference-ar`
- allowed files: `05-coding-problems/01-prefix-sum-and-difference-arrays/problems/`
- goal: Three solved problems, both languages, shared cases.
- checks: python3 -m pytest -p no:cacheprovider 05-coding-problems/01-prefix-sum-and-difference-arrays/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New coding pattern 01-prefix-sum-and-difference-arrays: three referenc`

### AT-2511: New coding pattern folder segment-tree-and-fenwick: README and PROBLEMS

- id: AT-2511
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2511-new-coding-pattern-folder-segment-tree-and-fenwick`
- allowed files: `05-coding-problems/segment-tree-and-fenwick/README.md`; `05-coding-problems/segment-tree-and-fenwick/PROBLEMS.md`
- goal: Pattern guide with recognition signals and a ten-problem ladder.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New coding pattern folder segment-tree-and-fenwick: README and PROBLEM`

### AT-2512: New coding pattern segment-tree-and-fenwick: three reference problems with Java and Python

- id: AT-2512
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2512-new-coding-pattern-segment-tree-and-fenwick-three`
- allowed files: `05-coding-problems/segment-tree-and-fenwick/problems/`
- goal: Three solved problems, both languages, shared cases.
- checks: python3 -m pytest -p no:cacheprovider 05-coding-problems/segment-tree-and-fenwick/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New coding pattern segment-tree-and-fenwick: three reference problems `

### AT-2513: New coding pattern folder topological-sort-and-dag: README and PROBLEMS

- id: AT-2513
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2513-new-coding-pattern-folder-topological-sort-and-dag`
- allowed files: `05-coding-problems/topological-sort-and-dag/README.md`; `05-coding-problems/topological-sort-and-dag/PROBLEMS.md`
- goal: Pattern guide with recognition signals and a ten-problem ladder.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New coding pattern folder topological-sort-and-dag: README and PROBLEM`

### AT-2514: New coding pattern topological-sort-and-dag: three reference problems with Java and Python

- id: AT-2514
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2514-new-coding-pattern-topological-sort-and-dag-three`
- allowed files: `05-coding-problems/topological-sort-and-dag/problems/`
- goal: Three solved problems, both languages, shared cases.
- checks: python3 -m pytest -p no:cacheprovider 05-coding-problems/topological-sort-and-dag/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New coding pattern topological-sort-and-dag: three reference problems `

### AT-2515: New coding pattern folder shortest-paths-dijkstra-bellman: README and PROBLEMS

- id: AT-2515
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2515-new-coding-pattern-folder-shortest-paths-dijkstra`
- allowed files: `05-coding-problems/shortest-paths-dijkstra-bellman/README.md`; `05-coding-problems/shortest-paths-dijkstra-bellman/PROBLEMS.md`
- goal: Pattern guide with recognition signals and a ten-problem ladder.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New coding pattern folder shortest-paths-dijkstra-bellman: README and `

### AT-2516: New coding pattern shortest-paths-dijkstra-bellman: three reference problems with Java and Python

- id: AT-2516
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2516-new-coding-pattern-shortest-paths-dijkstra-bellman`
- allowed files: `05-coding-problems/shortest-paths-dijkstra-bellman/problems/`
- goal: Three solved problems, both languages, shared cases.
- checks: python3 -m pytest -p no:cacheprovider 05-coding-problems/shortest-paths-dijkstra-bellman/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New coding pattern shortest-paths-dijkstra-bellman: three reference pr`

### AT-2517: New coding pattern folder string-matching-kmp-rabin-karp: README and PROBLEMS

- id: AT-2517
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2517-new-coding-pattern-folder-string-matching-kmp-rabi`
- allowed files: `05-coding-problems/string-matching-kmp-rabin-karp/README.md`; `05-coding-problems/string-matching-kmp-rabin-karp/PROBLEMS.md`
- goal: Pattern guide with recognition signals and a ten-problem ladder.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New coding pattern folder string-matching-kmp-rabin-karp: README and P`

### AT-2518: New coding pattern string-matching-kmp-rabin-karp: three reference problems with Java and Python

- id: AT-2518
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2518-new-coding-pattern-string-matching-kmp-rabin-karp`
- allowed files: `05-coding-problems/string-matching-kmp-rabin-karp/problems/`
- goal: Three solved problems, both languages, shared cases.
- checks: python3 -m pytest -p no:cacheprovider 05-coding-problems/string-matching-kmp-rabin-karp/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New coding pattern string-matching-kmp-rabin-karp: three reference pro`

### AT-2519: New coding pattern folder bitmask-dp: README and PROBLEMS

- id: AT-2519
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2519-new-coding-pattern-folder-bitmask-dp-readme-and-pr`
- allowed files: `05-coding-problems/bitmask-dp/README.md`; `05-coding-problems/bitmask-dp/PROBLEMS.md`
- goal: Pattern guide with recognition signals and a ten-problem ladder.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New coding pattern folder bitmask-dp: README and PROBLEMS`

### AT-2520: New coding pattern bitmask-dp: three reference problems with Java and Python

- id: AT-2520
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2520-new-coding-pattern-bitmask-dp-three-reference-prob`
- allowed files: `05-coding-problems/bitmask-dp/problems/`
- goal: Three solved problems, both languages, shared cases.
- checks: python3 -m pytest -p no:cacheprovider 05-coding-problems/bitmask-dp/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New coding pattern bitmask-dp: three reference problems with Java and `

### AT-2521: New coding pattern folder meet-in-the-middle: README and PROBLEMS

- id: AT-2521
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2521-new-coding-pattern-folder-meet-in-the-middle-readm`
- allowed files: `05-coding-problems/meet-in-the-middle/README.md`; `05-coding-problems/meet-in-the-middle/PROBLEMS.md`
- goal: Pattern guide with recognition signals and a ten-problem ladder.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New coding pattern folder meet-in-the-middle: README and PROBLEMS`

### AT-2522: New coding pattern meet-in-the-middle: three reference problems with Java and Python

- id: AT-2522
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2522-new-coding-pattern-meet-in-the-middle-three-refere`
- allowed files: `05-coding-problems/meet-in-the-middle/problems/`
- goal: Three solved problems, both languages, shared cases.
- checks: python3 -m pytest -p no:cacheprovider 05-coding-problems/meet-in-the-middle/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New coding pattern meet-in-the-middle: three reference problems with J`

### AT-2523: New coding pattern folder monotonic-queue: README and PROBLEMS

- id: AT-2523
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2523-new-coding-pattern-folder-monotonic-queue-readme-a`
- allowed files: `05-coding-problems/monotonic-queue/README.md`; `05-coding-problems/monotonic-queue/PROBLEMS.md`
- goal: Pattern guide with recognition signals and a ten-problem ladder.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New coding pattern folder monotonic-queue: README and PROBLEMS`

### AT-2524: New coding pattern monotonic-queue: three reference problems with Java and Python

- id: AT-2524
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2524-new-coding-pattern-monotonic-queue-three-reference`
- allowed files: `05-coding-problems/monotonic-queue/problems/`
- goal: Three solved problems, both languages, shared cases.
- checks: python3 -m pytest -p no:cacheprovider 05-coding-problems/monotonic-queue/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New coding pattern monotonic-queue: three reference problems with Java`

### AT-2525: New coding pattern folder sweep-line-geometry: README and PROBLEMS

- id: AT-2525
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2525-new-coding-pattern-folder-sweep-line-geometry-read`
- allowed files: `05-coding-problems/sweep-line-geometry/README.md`; `05-coding-problems/sweep-line-geometry/PROBLEMS.md`
- goal: Pattern guide with recognition signals and a ten-problem ladder.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New coding pattern folder sweep-line-geometry: README and PROBLEMS`

### AT-2526: New coding pattern sweep-line-geometry: three reference problems with Java and Python

- id: AT-2526
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2526-new-coding-pattern-sweep-line-geometry-three-refer`
- allowed files: `05-coding-problems/sweep-line-geometry/problems/`
- goal: Three solved problems, both languages, shared cases.
- checks: python3 -m pytest -p no:cacheprovider 05-coding-problems/sweep-line-geometry/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New coding pattern sweep-line-geometry: three reference problems with `

### AT-2527: New coding pattern folder interval-trees: README and PROBLEMS

- id: AT-2527
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2527-new-coding-pattern-folder-interval-trees-readme-an`
- allowed files: `05-coding-problems/interval-trees/README.md`; `05-coding-problems/interval-trees/PROBLEMS.md`
- goal: Pattern guide with recognition signals and a ten-problem ladder.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New coding pattern folder interval-trees: README and PROBLEMS`

### AT-2528: New coding pattern interval-trees: three reference problems with Java and Python

- id: AT-2528
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2528-new-coding-pattern-interval-trees-three-reference`
- allowed files: `05-coding-problems/interval-trees/problems/`
- goal: Three solved problems, both languages, shared cases.
- checks: python3 -m pytest -p no:cacheprovider 05-coding-problems/interval-trees/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New coding pattern interval-trees: three reference problems with Java `

### AT-2529: New coding pattern folder tries-advanced: README and PROBLEMS

- id: AT-2529
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2529-new-coding-pattern-folder-tries-advanced-readme-an`
- allowed files: `05-coding-problems/tries-advanced/README.md`; `05-coding-problems/tries-advanced/PROBLEMS.md`
- goal: Pattern guide with recognition signals and a ten-problem ladder.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New coding pattern folder tries-advanced: README and PROBLEMS`

### AT-2530: New coding pattern tries-advanced: three reference problems with Java and Python

- id: AT-2530
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2530-new-coding-pattern-tries-advanced-three-reference`
- allowed files: `05-coding-problems/tries-advanced/problems/`
- goal: Three solved problems, both languages, shared cases.
- checks: python3 -m pytest -p no:cacheprovider 05-coding-problems/tries-advanced/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New coding pattern tries-advanced: three reference problems with Java `

### AT-2531: New coding pattern folder math-and-number-theory: README and PROBLEMS

- id: AT-2531
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2531-new-coding-pattern-folder-math-and-number-theory-r`
- allowed files: `05-coding-problems/math-and-number-theory/README.md`; `05-coding-problems/math-and-number-theory/PROBLEMS.md`
- goal: Pattern guide with recognition signals and a ten-problem ladder.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New coding pattern folder math-and-number-theory: README and PROBLEMS`

### AT-2532: New coding pattern math-and-number-theory: three reference problems with Java and Python

- id: AT-2532
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2532-new-coding-pattern-math-and-number-theory-three-re`
- allowed files: `05-coding-problems/math-and-number-theory/problems/`
- goal: Three solved problems, both languages, shared cases.
- checks: python3 -m pytest -p no:cacheprovider 05-coding-problems/math-and-number-theory/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New coding pattern math-and-number-theory: three reference problems wi`

### AT-2533: New coding pattern folder game-theory-minimax: README and PROBLEMS

- id: AT-2533
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2533-new-coding-pattern-folder-game-theory-minimax-read`
- allowed files: `05-coding-problems/game-theory-minimax/README.md`; `05-coding-problems/game-theory-minimax/PROBLEMS.md`
- goal: Pattern guide with recognition signals and a ten-problem ladder.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New coding pattern folder game-theory-minimax: README and PROBLEMS`

### AT-2534: New coding pattern game-theory-minimax: three reference problems with Java and Python

- id: AT-2534
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2534-new-coding-pattern-game-theory-minimax-three-refer`
- allowed files: `05-coding-problems/game-theory-minimax/problems/`
- goal: Three solved problems, both languages, shared cases.
- checks: python3 -m pytest -p no:cacheprovider 05-coding-problems/game-theory-minimax/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New coding pattern game-theory-minimax: three reference problems with `

### AT-2535: New coding pattern folder randomized-algorithms-reservoir: README and PROBLEMS

- id: AT-2535
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2535-new-coding-pattern-folder-randomized-algorithms-re`
- allowed files: `05-coding-problems/randomized-algorithms-reservoir/README.md`; `05-coding-problems/randomized-algorithms-reservoir/PROBLEMS.md`
- goal: Pattern guide with recognition signals and a ten-problem ladder.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New coding pattern folder randomized-algorithms-reservoir: README and `

### AT-2536: New coding pattern randomized-algorithms-reservoir: three reference problems with Java and Python

- id: AT-2536
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2536-new-coding-pattern-randomized-algorithms-reservoir`
- allowed files: `05-coding-problems/randomized-algorithms-reservoir/problems/`
- goal: Three solved problems, both languages, shared cases.
- checks: python3 -m pytest -p no:cacheprovider 05-coding-problems/randomized-algorithms-reservoir/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New coding pattern randomized-algorithms-reservoir: three reference pr`

### AT-2537: New coding pattern folder mst-kruskal-prim: README and PROBLEMS

- id: AT-2537
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2537-new-coding-pattern-folder-mst-kruskal-prim-readme`
- allowed files: `05-coding-problems/mst-kruskal-prim/README.md`; `05-coding-problems/mst-kruskal-prim/PROBLEMS.md`
- goal: Pattern guide with recognition signals and a ten-problem ladder.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New coding pattern folder mst-kruskal-prim: README and PROBLEMS`

### AT-2538: New coding pattern mst-kruskal-prim: three reference problems with Java and Python

- id: AT-2538
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2538-new-coding-pattern-mst-kruskal-prim-three-referenc`
- allowed files: `05-coding-problems/mst-kruskal-prim/problems/`
- goal: Three solved problems, both languages, shared cases.
- checks: python3 -m pytest -p no:cacheprovider 05-coding-problems/mst-kruskal-prim/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New coding pattern mst-kruskal-prim: three reference problems with Jav`

### AT-2539: New coding pattern folder matrix-and-grid-patterns: README and PROBLEMS

- id: AT-2539
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2539-new-coding-pattern-folder-matrix-and-grid-patterns`
- allowed files: `05-coding-problems/matrix-and-grid-patterns/README.md`; `05-coding-problems/matrix-and-grid-patterns/PROBLEMS.md`
- goal: Pattern guide with recognition signals and a ten-problem ladder.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New coding pattern folder matrix-and-grid-patterns: README and PROBLEM`

### AT-2540: New coding pattern matrix-and-grid-patterns: three reference problems with Java and Python

- id: AT-2540
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2540-new-coding-pattern-matrix-and-grid-patterns-three`
- allowed files: `05-coding-problems/matrix-and-grid-patterns/problems/`
- goal: Three solved problems, both languages, shared cases.
- checks: python3 -m pytest -p no:cacheprovider 05-coding-problems/matrix-and-grid-patterns/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New coding pattern matrix-and-grid-patterns: three reference problems `

### AT-2541: New coding pattern folder design-data-structure-problems: README and PROBLEMS

- id: AT-2541
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2541-new-coding-pattern-folder-design-data-structure-pr`
- allowed files: `05-coding-problems/design-data-structure-problems/README.md`; `05-coding-problems/design-data-structure-problems/PROBLEMS.md`
- goal: Pattern guide with recognition signals and a ten-problem ladder.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New coding pattern folder design-data-structure-problems: README and P`

### AT-2542: New coding pattern design-data-structure-problems: three reference problems with Java and Python

- id: AT-2542
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2542-new-coding-pattern-design-data-structure-problems`
- allowed files: `05-coding-problems/design-data-structure-problems/problems/`
- goal: Three solved problems, both languages, shared cases.
- checks: python3 -m pytest -p no:cacheprovider 05-coding-problems/design-data-structure-problems/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New coding pattern design-data-structure-problems: three reference pro`

### AT-2543: New coding pattern folder concurrency-coding-problems: README and PROBLEMS

- id: AT-2543
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2543-new-coding-pattern-folder-concurrency-coding-probl`
- allowed files: `05-coding-problems/concurrency-coding-problems/README.md`; `05-coding-problems/concurrency-coding-problems/PROBLEMS.md`
- goal: Pattern guide with recognition signals and a ten-problem ladder.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New coding pattern folder concurrency-coding-problems: README and PROB`

### AT-2544: New coding pattern concurrency-coding-problems: three reference problems with Java and Python

- id: AT-2544
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2544-new-coding-pattern-concurrency-coding-problems-thr`
- allowed files: `05-coding-problems/concurrency-coding-problems/problems/`
- goal: Three solved problems, both languages, shared cases.
- checks: python3 -m pytest -p no:cacheprovider 05-coding-problems/concurrency-coding-problems/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New coding pattern concurrency-coding-problems: three reference proble`
