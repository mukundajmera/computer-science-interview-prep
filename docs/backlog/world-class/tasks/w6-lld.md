# W6: New topics (lld)

261 tasks, first ID AT-1788, last ID AT-2048 (checkpoints may be interleaved). Global rules and the PR template are in [../README.md](../README.md). Each task is one branch, one commit and one PR; touch only the listed files.

### AT-1788: LLD: New LLD project bowling-scoreboard: core docs

- id: AT-1788
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-1788-lld-new-lld-project-bowling-scoreboard-core-docs`
- allowed files: `02-lld-projects/bowling-scoreboard/PROBLEM.md`; `02-lld-projects/bowling-scoreboard/APPROACH.md`; `02-lld-projects/bowling-scoreboard/DESIGN.md`
- goal: Create the folder with PROBLEM.md, APPROACH.md, DESIGN.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project bowling-scoreboard: core docs`

### AT-1789: LLD: New LLD project bowling-scoreboard: remaining docs

- id: AT-1789
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: all AT-1787..AT-1788
- branch: `agent-task/at-1789-lld-new-lld-project-bowling-scoreboard-remaining-d`
- allowed files: `02-lld-projects/bowling-scoreboard/STRONG-ANSWER.md`; `02-lld-projects/bowling-scoreboard/PITFALLS.md`; `02-lld-projects/bowling-scoreboard/FOLLOW-UPS.md`; `02-lld-projects/bowling-scoreboard/RUBRIC.md`; `02-lld-projects/bowling-scoreboard/CODE-WALKTHROUGH.md`
- goal: Write STRONG-ANSWER.md, PITFALLS.md, FOLLOW-UPS.md, RUBRIC.md, CODE-WALKTHROUGH.md.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project bowling-scoreboard: remaining docs`

### AT-1790: LLD: New LLD project bowling-scoreboard: diagrams

- id: AT-1790
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: all AT-1787..AT-1789
- branch: `agent-task/at-1790-lld-new-lld-project-bowling-scoreboard-diagrams`
- allowed files: `02-lld-projects/bowling-scoreboard/diagrams/*.mmd`; `02-lld-projects/bowling-scoreboard/DESIGN.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project bowling-scoreboard: diagrams`

### AT-1791: LLD: New LLD project bowling-scoreboard: Python v1-basic with tests

- id: AT-1791
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, all AT-1787..AT-1790
- branch: `agent-task/at-1791-lld-new-lld-project-bowling-scoreboard-python-v1-b`
- allowed files: `02-lld-projects/bowling-scoreboard/python/v1-basic/`; `02-lld-projects/bowling-scoreboard/python/tests/`
- goal: Minimal correct implementation plus tests.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/bowling-scoreboard/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project bowling-scoreboard: Python v1-basic with tests`

### AT-1792: LLD: New LLD project bowling-scoreboard: Python v2-extended

- id: AT-1792
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: all AT-1787..AT-1791
- branch: `agent-task/at-1792-lld-new-lld-project-bowling-scoreboard-python-v2-e`
- allowed files: `02-lld-projects/bowling-scoreboard/python/v2-extended/`; `02-lld-projects/bowling-scoreboard/python/tests/`
- goal: Concurrency, limits and failure handling named in PITFALLS.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/bowling-scoreboard/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project bowling-scoreboard: Python v2-extended`

### AT-1793: LLD: New LLD project bowling-scoreboard: Python v3-optimized

- id: AT-1793
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: all AT-1787..AT-1792
- branch: `agent-task/at-1793-lld-new-lld-project-bowling-scoreboard-python-v3-o`
- allowed files: `02-lld-projects/bowling-scoreboard/python/v3-optimized/`; `02-lld-projects/bowling-scoreboard/python/tests/`
- goal: Optimized structure with a measured micro-benchmark in the test file.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/bowling-scoreboard/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project bowling-scoreboard: Python v3-optimized`

### AT-1794: LLD: New LLD project bowling-scoreboard: Java v1-basic

- id: AT-1794
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, all AT-1787..AT-1793
- branch: `agent-task/at-1794-lld-new-lld-project-bowling-scoreboard-java-v1-bas`
- allowed files: `02-lld-projects/bowling-scoreboard/java/v1-basic/`; `02-lld-projects/bowling-scoreboard/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project bowling-scoreboard: Java v1-basic`

### AT-1795: LLD: New LLD project bowling-scoreboard: Java v2-extended

- id: AT-1795
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: all AT-1787..AT-1794
- branch: `agent-task/at-1795-lld-new-lld-project-bowling-scoreboard-java-v2-ext`
- allowed files: `02-lld-projects/bowling-scoreboard/java/v2-extended/`; `02-lld-projects/bowling-scoreboard/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project bowling-scoreboard: Java v2-extended`

### AT-1796: LLD: New LLD project bowling-scoreboard: Java v3-optimized

- id: AT-1796
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: all AT-1787..AT-1795
- branch: `agent-task/at-1796-lld-new-lld-project-bowling-scoreboard-java-v3-opt`
- allowed files: `02-lld-projects/bowling-scoreboard/java/v3-optimized/`; `02-lld-projects/bowling-scoreboard/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project bowling-scoreboard: Java v3-optimized`

### AT-1797: LLD: New LLD project tetris-game: core docs

- id: AT-1797
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-1797-lld-new-lld-project-tetris-game-core-docs`
- allowed files: `02-lld-projects/tetris-game/PROBLEM.md`; `02-lld-projects/tetris-game/APPROACH.md`; `02-lld-projects/tetris-game/DESIGN.md`
- goal: Create the folder with PROBLEM.md, APPROACH.md, DESIGN.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project tetris-game: core docs`

### AT-1798: LLD: New LLD project tetris-game: remaining docs

- id: AT-1798
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-1787, AT-1797
- branch: `agent-task/at-1798-lld-new-lld-project-tetris-game-remaining-docs`
- allowed files: `02-lld-projects/tetris-game/STRONG-ANSWER.md`; `02-lld-projects/tetris-game/PITFALLS.md`; `02-lld-projects/tetris-game/FOLLOW-UPS.md`; `02-lld-projects/tetris-game/RUBRIC.md`; `02-lld-projects/tetris-game/CODE-WALKTHROUGH.md`
- goal: Write STRONG-ANSWER.md, PITFALLS.md, FOLLOW-UPS.md, RUBRIC.md, CODE-WALKTHROUGH.md.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project tetris-game: remaining docs`

### AT-1799: LLD: New LLD project tetris-game: diagrams

- id: AT-1799
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, all AT-1797..AT-1798
- branch: `agent-task/at-1799-lld-new-lld-project-tetris-game-diagrams`
- allowed files: `02-lld-projects/tetris-game/diagrams/*.mmd`; `02-lld-projects/tetris-game/DESIGN.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project tetris-game: diagrams`

### AT-1800: LLD: New LLD project tetris-game: Python v1-basic with tests

- id: AT-1800
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-1797..AT-1799
- branch: `agent-task/at-1800-lld-new-lld-project-tetris-game-python-v1-basic-wi`
- allowed files: `02-lld-projects/tetris-game/python/v1-basic/`; `02-lld-projects/tetris-game/python/tests/`
- goal: Minimal correct implementation plus tests.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/tetris-game/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project tetris-game: Python v1-basic with tests`

### AT-1801: LLD: New LLD project tetris-game: Python v2-extended

- id: AT-1801
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1797..AT-1800
- branch: `agent-task/at-1801-lld-new-lld-project-tetris-game-python-v2-extended`
- allowed files: `02-lld-projects/tetris-game/python/v2-extended/`; `02-lld-projects/tetris-game/python/tests/`
- goal: Concurrency, limits and failure handling named in PITFALLS.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/tetris-game/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project tetris-game: Python v2-extended`

### AT-1802: LLD: New LLD project tetris-game: Python v3-optimized

- id: AT-1802
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1797..AT-1801
- branch: `agent-task/at-1802-lld-new-lld-project-tetris-game-python-v3-optimize`
- allowed files: `02-lld-projects/tetris-game/python/v3-optimized/`; `02-lld-projects/tetris-game/python/tests/`
- goal: Optimized structure with a measured micro-benchmark in the test file.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/tetris-game/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project tetris-game: Python v3-optimized`

### AT-1803: LLD: New LLD project tetris-game: Java v1-basic

- id: AT-1803
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-1797..AT-1802
- branch: `agent-task/at-1803-lld-new-lld-project-tetris-game-java-v1-basic`
- allowed files: `02-lld-projects/tetris-game/java/v1-basic/`; `02-lld-projects/tetris-game/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project tetris-game: Java v1-basic`

### AT-1804: LLD: New LLD project tetris-game: Java v2-extended

- id: AT-1804
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1797..AT-1803
- branch: `agent-task/at-1804-lld-new-lld-project-tetris-game-java-v2-extended`
- allowed files: `02-lld-projects/tetris-game/java/v2-extended/`; `02-lld-projects/tetris-game/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project tetris-game: Java v2-extended`

### AT-1805: LLD: New LLD project tetris-game: Java v3-optimized

- id: AT-1805
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1797..AT-1804
- branch: `agent-task/at-1805-lld-new-lld-project-tetris-game-java-v3-optimized`
- allowed files: `02-lld-projects/tetris-game/java/v3-optimized/`; `02-lld-projects/tetris-game/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project tetris-game: Java v3-optimized`

### AT-1806: LLD: New LLD project minesweeper: core docs

- id: AT-1806
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-1806-lld-new-lld-project-minesweeper-core-docs`
- allowed files: `02-lld-projects/minesweeper/PROBLEM.md`; `02-lld-projects/minesweeper/APPROACH.md`; `02-lld-projects/minesweeper/DESIGN.md`
- goal: Create the folder with PROBLEM.md, APPROACH.md, DESIGN.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project minesweeper: core docs`

### AT-1807: LLD: New LLD project minesweeper: remaining docs

- id: AT-1807
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-1787, AT-1806
- branch: `agent-task/at-1807-lld-new-lld-project-minesweeper-remaining-docs`
- allowed files: `02-lld-projects/minesweeper/STRONG-ANSWER.md`; `02-lld-projects/minesweeper/PITFALLS.md`; `02-lld-projects/minesweeper/FOLLOW-UPS.md`; `02-lld-projects/minesweeper/RUBRIC.md`; `02-lld-projects/minesweeper/CODE-WALKTHROUGH.md`
- goal: Write STRONG-ANSWER.md, PITFALLS.md, FOLLOW-UPS.md, RUBRIC.md, CODE-WALKTHROUGH.md.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project minesweeper: remaining docs`

### AT-1808: LLD: New LLD project minesweeper: diagrams

- id: AT-1808
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, all AT-1806..AT-1807
- branch: `agent-task/at-1808-lld-new-lld-project-minesweeper-diagrams`
- allowed files: `02-lld-projects/minesweeper/diagrams/*.mmd`; `02-lld-projects/minesweeper/DESIGN.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project minesweeper: diagrams`

### AT-1809: LLD: New LLD project minesweeper: Python v1-basic with tests

- id: AT-1809
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-1806..AT-1808
- branch: `agent-task/at-1809-lld-new-lld-project-minesweeper-python-v1-basic-wi`
- allowed files: `02-lld-projects/minesweeper/python/v1-basic/`; `02-lld-projects/minesweeper/python/tests/`
- goal: Minimal correct implementation plus tests.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/minesweeper/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project minesweeper: Python v1-basic with tests`

### AT-1810: LLD: New LLD project minesweeper: Python v2-extended

- id: AT-1810
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1806..AT-1809
- branch: `agent-task/at-1810-lld-new-lld-project-minesweeper-python-v2-extended`
- allowed files: `02-lld-projects/minesweeper/python/v2-extended/`; `02-lld-projects/minesweeper/python/tests/`
- goal: Concurrency, limits and failure handling named in PITFALLS.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/minesweeper/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project minesweeper: Python v2-extended`

### AT-1811: LLD: New LLD project minesweeper: Python v3-optimized

- id: AT-1811
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1806..AT-1810
- branch: `agent-task/at-1811-lld-new-lld-project-minesweeper-python-v3-optimize`
- allowed files: `02-lld-projects/minesweeper/python/v3-optimized/`; `02-lld-projects/minesweeper/python/tests/`
- goal: Optimized structure with a measured micro-benchmark in the test file.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/minesweeper/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project minesweeper: Python v3-optimized`

### AT-1812: LLD: New LLD project minesweeper: Java v1-basic

- id: AT-1812
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-1806..AT-1811
- branch: `agent-task/at-1812-lld-new-lld-project-minesweeper-java-v1-basic`
- allowed files: `02-lld-projects/minesweeper/java/v1-basic/`; `02-lld-projects/minesweeper/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project minesweeper: Java v1-basic`

### AT-1813: LLD: New LLD project minesweeper: Java v2-extended

- id: AT-1813
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1806..AT-1812
- branch: `agent-task/at-1813-lld-new-lld-project-minesweeper-java-v2-extended`
- allowed files: `02-lld-projects/minesweeper/java/v2-extended/`; `02-lld-projects/minesweeper/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project minesweeper: Java v2-extended`

### AT-1814: LLD: New LLD project minesweeper: Java v3-optimized

- id: AT-1814
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1806..AT-1813
- branch: `agent-task/at-1814-lld-new-lld-project-minesweeper-java-v3-optimized`
- allowed files: `02-lld-projects/minesweeper/java/v3-optimized/`; `02-lld-projects/minesweeper/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project minesweeper: Java v3-optimized`

### AT-1815: LLD: New LLD project calendar-scheduler-app: core docs

- id: AT-1815
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-1815-lld-new-lld-project-calendar-scheduler-app-core-do`
- allowed files: `02-lld-projects/calendar-scheduler-app/PROBLEM.md`; `02-lld-projects/calendar-scheduler-app/APPROACH.md`; `02-lld-projects/calendar-scheduler-app/DESIGN.md`
- goal: Create the folder with PROBLEM.md, APPROACH.md, DESIGN.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project calendar-scheduler-app: core docs`

### AT-1816: LLD: New LLD project calendar-scheduler-app: remaining docs

- id: AT-1816
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-1787, AT-1815
- branch: `agent-task/at-1816-lld-new-lld-project-calendar-scheduler-app-remaini`
- allowed files: `02-lld-projects/calendar-scheduler-app/STRONG-ANSWER.md`; `02-lld-projects/calendar-scheduler-app/PITFALLS.md`; `02-lld-projects/calendar-scheduler-app/FOLLOW-UPS.md`; `02-lld-projects/calendar-scheduler-app/RUBRIC.md`; `02-lld-projects/calendar-scheduler-app/CODE-WALKTHROUGH.md`
- goal: Write STRONG-ANSWER.md, PITFALLS.md, FOLLOW-UPS.md, RUBRIC.md, CODE-WALKTHROUGH.md.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project calendar-scheduler-app: remaining docs`

### AT-1817: LLD: New LLD project calendar-scheduler-app: diagrams

- id: AT-1817
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, all AT-1815..AT-1816
- branch: `agent-task/at-1817-lld-new-lld-project-calendar-scheduler-app-diagram`
- allowed files: `02-lld-projects/calendar-scheduler-app/diagrams/*.mmd`; `02-lld-projects/calendar-scheduler-app/DESIGN.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project calendar-scheduler-app: diagrams`

### AT-1818: LLD: New LLD project calendar-scheduler-app: Python v1-basic with tests

- id: AT-1818
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-1815..AT-1817
- branch: `agent-task/at-1818-lld-new-lld-project-calendar-scheduler-app-python`
- allowed files: `02-lld-projects/calendar-scheduler-app/python/v1-basic/`; `02-lld-projects/calendar-scheduler-app/python/tests/`
- goal: Minimal correct implementation plus tests.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/calendar-scheduler-app/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project calendar-scheduler-app: Python v1-basic with tests`

### AT-1819: LLD: New LLD project calendar-scheduler-app: Python v2-extended

- id: AT-1819
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1815..AT-1818
- branch: `agent-task/at-1819-lld-new-lld-project-calendar-scheduler-app-python`
- allowed files: `02-lld-projects/calendar-scheduler-app/python/v2-extended/`; `02-lld-projects/calendar-scheduler-app/python/tests/`
- goal: Concurrency, limits and failure handling named in PITFALLS.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/calendar-scheduler-app/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project calendar-scheduler-app: Python v2-extended`

### AT-1820: LLD: New LLD project calendar-scheduler-app: Python v3-optimized

- id: AT-1820
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1815..AT-1819
- branch: `agent-task/at-1820-lld-new-lld-project-calendar-scheduler-app-python`
- allowed files: `02-lld-projects/calendar-scheduler-app/python/v3-optimized/`; `02-lld-projects/calendar-scheduler-app/python/tests/`
- goal: Optimized structure with a measured micro-benchmark in the test file.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/calendar-scheduler-app/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project calendar-scheduler-app: Python v3-optimized`

### AT-1821: LLD: New LLD project calendar-scheduler-app: Java v1-basic

- id: AT-1821
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-1815..AT-1820
- branch: `agent-task/at-1821-lld-new-lld-project-calendar-scheduler-app-java-v1`
- allowed files: `02-lld-projects/calendar-scheduler-app/java/v1-basic/`; `02-lld-projects/calendar-scheduler-app/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project calendar-scheduler-app: Java v1-basic`

### AT-1822: LLD: New LLD project calendar-scheduler-app: Java v2-extended

- id: AT-1822
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1815..AT-1821
- branch: `agent-task/at-1822-lld-new-lld-project-calendar-scheduler-app-java-v2`
- allowed files: `02-lld-projects/calendar-scheduler-app/java/v2-extended/`; `02-lld-projects/calendar-scheduler-app/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project calendar-scheduler-app: Java v2-extended`

### AT-1823: LLD: New LLD project calendar-scheduler-app: Java v3-optimized

- id: AT-1823
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1815..AT-1822
- branch: `agent-task/at-1823-lld-new-lld-project-calendar-scheduler-app-java-v3`
- allowed files: `02-lld-projects/calendar-scheduler-app/java/v3-optimized/`; `02-lld-projects/calendar-scheduler-app/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project calendar-scheduler-app: Java v3-optimized`

### AT-1824: LLD: New LLD project kanban-board: core docs

- id: AT-1824
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-1824-lld-new-lld-project-kanban-board-core-docs`
- allowed files: `02-lld-projects/kanban-board/PROBLEM.md`; `02-lld-projects/kanban-board/APPROACH.md`; `02-lld-projects/kanban-board/DESIGN.md`
- goal: Create the folder with PROBLEM.md, APPROACH.md, DESIGN.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project kanban-board: core docs`

### AT-1825: LLD: New LLD project kanban-board: remaining docs

- id: AT-1825
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-1787, AT-1824
- branch: `agent-task/at-1825-lld-new-lld-project-kanban-board-remaining-docs`
- allowed files: `02-lld-projects/kanban-board/STRONG-ANSWER.md`; `02-lld-projects/kanban-board/PITFALLS.md`; `02-lld-projects/kanban-board/FOLLOW-UPS.md`; `02-lld-projects/kanban-board/RUBRIC.md`; `02-lld-projects/kanban-board/CODE-WALKTHROUGH.md`
- goal: Write STRONG-ANSWER.md, PITFALLS.md, FOLLOW-UPS.md, RUBRIC.md, CODE-WALKTHROUGH.md.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project kanban-board: remaining docs`

### AT-1826: LLD: New LLD project kanban-board: diagrams

- id: AT-1826
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, all AT-1824..AT-1825
- branch: `agent-task/at-1826-lld-new-lld-project-kanban-board-diagrams`
- allowed files: `02-lld-projects/kanban-board/diagrams/*.mmd`; `02-lld-projects/kanban-board/DESIGN.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project kanban-board: diagrams`

### AT-1827: LLD: New LLD project kanban-board: Python v1-basic with tests

- id: AT-1827
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-1824..AT-1826
- branch: `agent-task/at-1827-lld-new-lld-project-kanban-board-python-v1-basic-w`
- allowed files: `02-lld-projects/kanban-board/python/v1-basic/`; `02-lld-projects/kanban-board/python/tests/`
- goal: Minimal correct implementation plus tests.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/kanban-board/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project kanban-board: Python v1-basic with tests`

### AT-1828: LLD: New LLD project kanban-board: Python v2-extended

- id: AT-1828
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1824..AT-1827
- branch: `agent-task/at-1828-lld-new-lld-project-kanban-board-python-v2-extende`
- allowed files: `02-lld-projects/kanban-board/python/v2-extended/`; `02-lld-projects/kanban-board/python/tests/`
- goal: Concurrency, limits and failure handling named in PITFALLS.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/kanban-board/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project kanban-board: Python v2-extended`

### AT-1829: LLD: New LLD project kanban-board: Python v3-optimized

- id: AT-1829
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1824..AT-1828
- branch: `agent-task/at-1829-lld-new-lld-project-kanban-board-python-v3-optimiz`
- allowed files: `02-lld-projects/kanban-board/python/v3-optimized/`; `02-lld-projects/kanban-board/python/tests/`
- goal: Optimized structure with a measured micro-benchmark in the test file.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/kanban-board/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project kanban-board: Python v3-optimized`

### AT-1830: LLD: New LLD project kanban-board: Java v1-basic

- id: AT-1830
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-1824..AT-1829
- branch: `agent-task/at-1830-lld-new-lld-project-kanban-board-java-v1-basic`
- allowed files: `02-lld-projects/kanban-board/java/v1-basic/`; `02-lld-projects/kanban-board/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project kanban-board: Java v1-basic`

### AT-1831: LLD: New LLD project kanban-board: Java v2-extended

- id: AT-1831
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1824..AT-1830
- branch: `agent-task/at-1831-lld-new-lld-project-kanban-board-java-v2-extended`
- allowed files: `02-lld-projects/kanban-board/java/v2-extended/`; `02-lld-projects/kanban-board/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project kanban-board: Java v2-extended`

### AT-1832: LLD: New LLD project kanban-board: Java v3-optimized

- id: AT-1832
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1824..AT-1831
- branch: `agent-task/at-1832-lld-new-lld-project-kanban-board-java-v3-optimized`
- allowed files: `02-lld-projects/kanban-board/java/v3-optimized/`; `02-lld-projects/kanban-board/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project kanban-board: Java v3-optimized`

### AT-1833: LLD: New LLD project bank-account-ledger: core docs

- id: AT-1833
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-1833-lld-new-lld-project-bank-account-ledger-core-docs`
- allowed files: `02-lld-projects/bank-account-ledger/PROBLEM.md`; `02-lld-projects/bank-account-ledger/APPROACH.md`; `02-lld-projects/bank-account-ledger/DESIGN.md`
- goal: Create the folder with PROBLEM.md, APPROACH.md, DESIGN.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project bank-account-ledger: core docs`

### AT-1834: LLD: New LLD project bank-account-ledger: remaining docs

- id: AT-1834
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-1787, AT-1833
- branch: `agent-task/at-1834-lld-new-lld-project-bank-account-ledger-remaining`
- allowed files: `02-lld-projects/bank-account-ledger/STRONG-ANSWER.md`; `02-lld-projects/bank-account-ledger/PITFALLS.md`; `02-lld-projects/bank-account-ledger/FOLLOW-UPS.md`; `02-lld-projects/bank-account-ledger/RUBRIC.md`; `02-lld-projects/bank-account-ledger/CODE-WALKTHROUGH.md`
- goal: Write STRONG-ANSWER.md, PITFALLS.md, FOLLOW-UPS.md, RUBRIC.md, CODE-WALKTHROUGH.md.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project bank-account-ledger: remaining docs`

### AT-1835: LLD: New LLD project bank-account-ledger: diagrams

- id: AT-1835
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, all AT-1833..AT-1834
- branch: `agent-task/at-1835-lld-new-lld-project-bank-account-ledger-diagrams`
- allowed files: `02-lld-projects/bank-account-ledger/diagrams/*.mmd`; `02-lld-projects/bank-account-ledger/DESIGN.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project bank-account-ledger: diagrams`

### AT-1836: LLD: New LLD project bank-account-ledger: Python v1-basic with tests

- id: AT-1836
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-1833..AT-1835
- branch: `agent-task/at-1836-lld-new-lld-project-bank-account-ledger-python-v1`
- allowed files: `02-lld-projects/bank-account-ledger/python/v1-basic/`; `02-lld-projects/bank-account-ledger/python/tests/`
- goal: Minimal correct implementation plus tests.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/bank-account-ledger/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project bank-account-ledger: Python v1-basic with tests`

### AT-1837: LLD: New LLD project bank-account-ledger: Python v2-extended

- id: AT-1837
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1833..AT-1836
- branch: `agent-task/at-1837-lld-new-lld-project-bank-account-ledger-python-v2`
- allowed files: `02-lld-projects/bank-account-ledger/python/v2-extended/`; `02-lld-projects/bank-account-ledger/python/tests/`
- goal: Concurrency, limits and failure handling named in PITFALLS.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/bank-account-ledger/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project bank-account-ledger: Python v2-extended`

### AT-1838: LLD: New LLD project bank-account-ledger: Python v3-optimized

- id: AT-1838
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1833..AT-1837
- branch: `agent-task/at-1838-lld-new-lld-project-bank-account-ledger-python-v3`
- allowed files: `02-lld-projects/bank-account-ledger/python/v3-optimized/`; `02-lld-projects/bank-account-ledger/python/tests/`
- goal: Optimized structure with a measured micro-benchmark in the test file.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/bank-account-ledger/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project bank-account-ledger: Python v3-optimized`

### AT-1839: LLD: New LLD project bank-account-ledger: Java v1-basic

- id: AT-1839
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-1833..AT-1838
- branch: `agent-task/at-1839-lld-new-lld-project-bank-account-ledger-java-v1-ba`
- allowed files: `02-lld-projects/bank-account-ledger/java/v1-basic/`; `02-lld-projects/bank-account-ledger/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project bank-account-ledger: Java v1-basic`

### AT-1840: LLD: New LLD project bank-account-ledger: Java v2-extended

- id: AT-1840
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1833..AT-1839
- branch: `agent-task/at-1840-lld-new-lld-project-bank-account-ledger-java-v2-ex`
- allowed files: `02-lld-projects/bank-account-ledger/java/v2-extended/`; `02-lld-projects/bank-account-ledger/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project bank-account-ledger: Java v2-extended`

### AT-1841: LLD: New LLD project bank-account-ledger: Java v3-optimized

- id: AT-1841
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1833..AT-1840
- branch: `agent-task/at-1841-lld-new-lld-project-bank-account-ledger-java-v3-op`
- allowed files: `02-lld-projects/bank-account-ledger/java/v3-optimized/`; `02-lld-projects/bank-account-ledger/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project bank-account-ledger: Java v3-optimized`

### AT-1842: LLD: New LLD project cab-pricing-engine: core docs

- id: AT-1842
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-1842-lld-new-lld-project-cab-pricing-engine-core-docs`
- allowed files: `02-lld-projects/cab-pricing-engine/PROBLEM.md`; `02-lld-projects/cab-pricing-engine/APPROACH.md`; `02-lld-projects/cab-pricing-engine/DESIGN.md`
- goal: Create the folder with PROBLEM.md, APPROACH.md, DESIGN.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project cab-pricing-engine: core docs`

### AT-1843: LLD: New LLD project cab-pricing-engine: remaining docs

- id: AT-1843
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-1787, AT-1842
- branch: `agent-task/at-1843-lld-new-lld-project-cab-pricing-engine-remaining-d`
- allowed files: `02-lld-projects/cab-pricing-engine/STRONG-ANSWER.md`; `02-lld-projects/cab-pricing-engine/PITFALLS.md`; `02-lld-projects/cab-pricing-engine/FOLLOW-UPS.md`; `02-lld-projects/cab-pricing-engine/RUBRIC.md`; `02-lld-projects/cab-pricing-engine/CODE-WALKTHROUGH.md`
- goal: Write STRONG-ANSWER.md, PITFALLS.md, FOLLOW-UPS.md, RUBRIC.md, CODE-WALKTHROUGH.md.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project cab-pricing-engine: remaining docs`

### AT-1844: LLD: New LLD project cab-pricing-engine: diagrams

- id: AT-1844
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, all AT-1842..AT-1843
- branch: `agent-task/at-1844-lld-new-lld-project-cab-pricing-engine-diagrams`
- allowed files: `02-lld-projects/cab-pricing-engine/diagrams/*.mmd`; `02-lld-projects/cab-pricing-engine/DESIGN.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project cab-pricing-engine: diagrams`

### AT-1845: LLD: New LLD project cab-pricing-engine: Python v1-basic with tests

- id: AT-1845
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-1842..AT-1844
- branch: `agent-task/at-1845-lld-new-lld-project-cab-pricing-engine-python-v1-b`
- allowed files: `02-lld-projects/cab-pricing-engine/python/v1-basic/`; `02-lld-projects/cab-pricing-engine/python/tests/`
- goal: Minimal correct implementation plus tests.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/cab-pricing-engine/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project cab-pricing-engine: Python v1-basic with tests`

### AT-1846: LLD: New LLD project cab-pricing-engine: Python v2-extended

- id: AT-1846
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1842..AT-1845
- branch: `agent-task/at-1846-lld-new-lld-project-cab-pricing-engine-python-v2-e`
- allowed files: `02-lld-projects/cab-pricing-engine/python/v2-extended/`; `02-lld-projects/cab-pricing-engine/python/tests/`
- goal: Concurrency, limits and failure handling named in PITFALLS.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/cab-pricing-engine/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project cab-pricing-engine: Python v2-extended`

### AT-1847: LLD: New LLD project cab-pricing-engine: Python v3-optimized

- id: AT-1847
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1842..AT-1846
- branch: `agent-task/at-1847-lld-new-lld-project-cab-pricing-engine-python-v3-o`
- allowed files: `02-lld-projects/cab-pricing-engine/python/v3-optimized/`; `02-lld-projects/cab-pricing-engine/python/tests/`
- goal: Optimized structure with a measured micro-benchmark in the test file.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/cab-pricing-engine/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project cab-pricing-engine: Python v3-optimized`

### AT-1848: LLD: New LLD project cab-pricing-engine: Java v1-basic

- id: AT-1848
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-1842..AT-1847
- branch: `agent-task/at-1848-lld-new-lld-project-cab-pricing-engine-java-v1-bas`
- allowed files: `02-lld-projects/cab-pricing-engine/java/v1-basic/`; `02-lld-projects/cab-pricing-engine/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project cab-pricing-engine: Java v1-basic`

### AT-1849: LLD: New LLD project cab-pricing-engine: Java v2-extended

- id: AT-1849
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1842..AT-1848
- branch: `agent-task/at-1849-lld-new-lld-project-cab-pricing-engine-java-v2-ext`
- allowed files: `02-lld-projects/cab-pricing-engine/java/v2-extended/`; `02-lld-projects/cab-pricing-engine/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project cab-pricing-engine: Java v2-extended`

### AT-1850: LLD: New LLD project cab-pricing-engine: Java v3-optimized

- id: AT-1850
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1842..AT-1849
- branch: `agent-task/at-1850-lld-new-lld-project-cab-pricing-engine-java-v3-opt`
- allowed files: `02-lld-projects/cab-pricing-engine/java/v3-optimized/`; `02-lld-projects/cab-pricing-engine/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project cab-pricing-engine: Java v3-optimized`

### AT-1851: LLD: New LLD project coupon-rule-engine: core docs

- id: AT-1851
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-1851-lld-new-lld-project-coupon-rule-engine-core-docs`
- allowed files: `02-lld-projects/coupon-rule-engine/PROBLEM.md`; `02-lld-projects/coupon-rule-engine/APPROACH.md`; `02-lld-projects/coupon-rule-engine/DESIGN.md`
- goal: Create the folder with PROBLEM.md, APPROACH.md, DESIGN.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project coupon-rule-engine: core docs`

### AT-1852: LLD: New LLD project coupon-rule-engine: remaining docs

- id: AT-1852
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-1787, AT-1851
- branch: `agent-task/at-1852-lld-new-lld-project-coupon-rule-engine-remaining-d`
- allowed files: `02-lld-projects/coupon-rule-engine/STRONG-ANSWER.md`; `02-lld-projects/coupon-rule-engine/PITFALLS.md`; `02-lld-projects/coupon-rule-engine/FOLLOW-UPS.md`; `02-lld-projects/coupon-rule-engine/RUBRIC.md`; `02-lld-projects/coupon-rule-engine/CODE-WALKTHROUGH.md`
- goal: Write STRONG-ANSWER.md, PITFALLS.md, FOLLOW-UPS.md, RUBRIC.md, CODE-WALKTHROUGH.md.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project coupon-rule-engine: remaining docs`

### AT-1853: LLD: New LLD project coupon-rule-engine: diagrams

- id: AT-1853
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, all AT-1851..AT-1852
- branch: `agent-task/at-1853-lld-new-lld-project-coupon-rule-engine-diagrams`
- allowed files: `02-lld-projects/coupon-rule-engine/diagrams/*.mmd`; `02-lld-projects/coupon-rule-engine/DESIGN.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project coupon-rule-engine: diagrams`

### AT-1854: LLD: New LLD project coupon-rule-engine: Python v1-basic with tests

- id: AT-1854
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-1851..AT-1853
- branch: `agent-task/at-1854-lld-new-lld-project-coupon-rule-engine-python-v1-b`
- allowed files: `02-lld-projects/coupon-rule-engine/python/v1-basic/`; `02-lld-projects/coupon-rule-engine/python/tests/`
- goal: Minimal correct implementation plus tests.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/coupon-rule-engine/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project coupon-rule-engine: Python v1-basic with tests`

### AT-1855: LLD: New LLD project coupon-rule-engine: Python v2-extended

- id: AT-1855
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1851..AT-1854
- branch: `agent-task/at-1855-lld-new-lld-project-coupon-rule-engine-python-v2-e`
- allowed files: `02-lld-projects/coupon-rule-engine/python/v2-extended/`; `02-lld-projects/coupon-rule-engine/python/tests/`
- goal: Concurrency, limits and failure handling named in PITFALLS.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/coupon-rule-engine/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project coupon-rule-engine: Python v2-extended`

### AT-1856: LLD: New LLD project coupon-rule-engine: Python v3-optimized

- id: AT-1856
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1851..AT-1855
- branch: `agent-task/at-1856-lld-new-lld-project-coupon-rule-engine-python-v3-o`
- allowed files: `02-lld-projects/coupon-rule-engine/python/v3-optimized/`; `02-lld-projects/coupon-rule-engine/python/tests/`
- goal: Optimized structure with a measured micro-benchmark in the test file.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/coupon-rule-engine/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project coupon-rule-engine: Python v3-optimized`

### AT-1857: LLD: New LLD project coupon-rule-engine: Java v1-basic

- id: AT-1857
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-1851..AT-1856
- branch: `agent-task/at-1857-lld-new-lld-project-coupon-rule-engine-java-v1-bas`
- allowed files: `02-lld-projects/coupon-rule-engine/java/v1-basic/`; `02-lld-projects/coupon-rule-engine/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project coupon-rule-engine: Java v1-basic`

### AT-1858: LLD: New LLD project coupon-rule-engine: Java v2-extended

- id: AT-1858
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1851..AT-1857
- branch: `agent-task/at-1858-lld-new-lld-project-coupon-rule-engine-java-v2-ext`
- allowed files: `02-lld-projects/coupon-rule-engine/java/v2-extended/`; `02-lld-projects/coupon-rule-engine/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project coupon-rule-engine: Java v2-extended`

### AT-1859: LLD: New LLD project coupon-rule-engine: Java v3-optimized

- id: AT-1859
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1851..AT-1858
- branch: `agent-task/at-1859-lld-new-lld-project-coupon-rule-engine-java-v3-opt`
- allowed files: `02-lld-projects/coupon-rule-engine/java/v3-optimized/`; `02-lld-projects/coupon-rule-engine/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project coupon-rule-engine: Java v3-optimized`

### AT-1860: LLD: New LLD project voting-system: core docs

- id: AT-1860
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-1860-lld-new-lld-project-voting-system-core-docs`
- allowed files: `02-lld-projects/voting-system/PROBLEM.md`; `02-lld-projects/voting-system/APPROACH.md`; `02-lld-projects/voting-system/DESIGN.md`
- goal: Create the folder with PROBLEM.md, APPROACH.md, DESIGN.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project voting-system: core docs`

### AT-1861: LLD: New LLD project voting-system: remaining docs

- id: AT-1861
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-1787, AT-1860
- branch: `agent-task/at-1861-lld-new-lld-project-voting-system-remaining-docs`
- allowed files: `02-lld-projects/voting-system/STRONG-ANSWER.md`; `02-lld-projects/voting-system/PITFALLS.md`; `02-lld-projects/voting-system/FOLLOW-UPS.md`; `02-lld-projects/voting-system/RUBRIC.md`; `02-lld-projects/voting-system/CODE-WALKTHROUGH.md`
- goal: Write STRONG-ANSWER.md, PITFALLS.md, FOLLOW-UPS.md, RUBRIC.md, CODE-WALKTHROUGH.md.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project voting-system: remaining docs`

### AT-1862: LLD: New LLD project voting-system: diagrams

- id: AT-1862
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, all AT-1860..AT-1861
- branch: `agent-task/at-1862-lld-new-lld-project-voting-system-diagrams`
- allowed files: `02-lld-projects/voting-system/diagrams/*.mmd`; `02-lld-projects/voting-system/DESIGN.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project voting-system: diagrams`

### AT-1863: LLD: New LLD project voting-system: Python v1-basic with tests

- id: AT-1863
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-1860..AT-1862
- branch: `agent-task/at-1863-lld-new-lld-project-voting-system-python-v1-basic`
- allowed files: `02-lld-projects/voting-system/python/v1-basic/`; `02-lld-projects/voting-system/python/tests/`
- goal: Minimal correct implementation plus tests.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/voting-system/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project voting-system: Python v1-basic with tests`

### AT-1864: LLD: New LLD project voting-system: Python v2-extended

- id: AT-1864
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1860..AT-1863
- branch: `agent-task/at-1864-lld-new-lld-project-voting-system-python-v2-extend`
- allowed files: `02-lld-projects/voting-system/python/v2-extended/`; `02-lld-projects/voting-system/python/tests/`
- goal: Concurrency, limits and failure handling named in PITFALLS.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/voting-system/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project voting-system: Python v2-extended`

### AT-1865: LLD: New LLD project voting-system: Python v3-optimized

- id: AT-1865
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1860..AT-1864
- branch: `agent-task/at-1865-lld-new-lld-project-voting-system-python-v3-optimi`
- allowed files: `02-lld-projects/voting-system/python/v3-optimized/`; `02-lld-projects/voting-system/python/tests/`
- goal: Optimized structure with a measured micro-benchmark in the test file.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/voting-system/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project voting-system: Python v3-optimized`

### AT-1866: LLD: New LLD project voting-system: Java v1-basic

- id: AT-1866
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-1860..AT-1865
- branch: `agent-task/at-1866-lld-new-lld-project-voting-system-java-v1-basic`
- allowed files: `02-lld-projects/voting-system/java/v1-basic/`; `02-lld-projects/voting-system/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project voting-system: Java v1-basic`

### AT-1867: LLD: New LLD project voting-system: Java v2-extended

- id: AT-1867
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1860..AT-1866
- branch: `agent-task/at-1867-lld-new-lld-project-voting-system-java-v2-extended`
- allowed files: `02-lld-projects/voting-system/java/v2-extended/`; `02-lld-projects/voting-system/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project voting-system: Java v2-extended`

### AT-1868: LLD: New LLD project voting-system: Java v3-optimized

- id: AT-1868
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1860..AT-1867
- branch: `agent-task/at-1868-lld-new-lld-project-voting-system-java-v3-optimize`
- allowed files: `02-lld-projects/voting-system/java/v3-optimized/`; `02-lld-projects/voting-system/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project voting-system: Java v3-optimized`

### AT-1869: LLD: New LLD project spreadsheet-formula-engine: core docs

- id: AT-1869
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-1869-lld-new-lld-project-spreadsheet-formula-engine-cor`
- allowed files: `02-lld-projects/spreadsheet-formula-engine/PROBLEM.md`; `02-lld-projects/spreadsheet-formula-engine/APPROACH.md`; `02-lld-projects/spreadsheet-formula-engine/DESIGN.md`
- goal: Create the folder with PROBLEM.md, APPROACH.md, DESIGN.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project spreadsheet-formula-engine: core docs`

### AT-1870: LLD: New LLD project spreadsheet-formula-engine: remaining docs

- id: AT-1870
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-1787, AT-1869
- branch: `agent-task/at-1870-lld-new-lld-project-spreadsheet-formula-engine-rem`
- allowed files: `02-lld-projects/spreadsheet-formula-engine/STRONG-ANSWER.md`; `02-lld-projects/spreadsheet-formula-engine/PITFALLS.md`; `02-lld-projects/spreadsheet-formula-engine/FOLLOW-UPS.md`; `02-lld-projects/spreadsheet-formula-engine/RUBRIC.md`; `02-lld-projects/spreadsheet-formula-engine/CODE-WALKTHROUGH.md`
- goal: Write STRONG-ANSWER.md, PITFALLS.md, FOLLOW-UPS.md, RUBRIC.md, CODE-WALKTHROUGH.md.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project spreadsheet-formula-engine: remaining docs`

### AT-1871: LLD: New LLD project spreadsheet-formula-engine: diagrams

- id: AT-1871
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, all AT-1869..AT-1870
- branch: `agent-task/at-1871-lld-new-lld-project-spreadsheet-formula-engine-dia`
- allowed files: `02-lld-projects/spreadsheet-formula-engine/diagrams/*.mmd`; `02-lld-projects/spreadsheet-formula-engine/DESIGN.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project spreadsheet-formula-engine: diagrams`

### AT-1872: LLD: New LLD project spreadsheet-formula-engine: Python v1-basic with tests

- id: AT-1872
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-1869..AT-1871
- branch: `agent-task/at-1872-lld-new-lld-project-spreadsheet-formula-engine-pyt`
- allowed files: `02-lld-projects/spreadsheet-formula-engine/python/v1-basic/`; `02-lld-projects/spreadsheet-formula-engine/python/tests/`
- goal: Minimal correct implementation plus tests.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/spreadsheet-formula-engine/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project spreadsheet-formula-engine: Python v1-basic with tests`

### AT-1873: LLD: New LLD project spreadsheet-formula-engine: Python v2-extended

- id: AT-1873
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1869..AT-1872
- branch: `agent-task/at-1873-lld-new-lld-project-spreadsheet-formula-engine-pyt`
- allowed files: `02-lld-projects/spreadsheet-formula-engine/python/v2-extended/`; `02-lld-projects/spreadsheet-formula-engine/python/tests/`
- goal: Concurrency, limits and failure handling named in PITFALLS.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/spreadsheet-formula-engine/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project spreadsheet-formula-engine: Python v2-extended`

### AT-1874: LLD: New LLD project spreadsheet-formula-engine: Python v3-optimized

- id: AT-1874
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1869..AT-1873
- branch: `agent-task/at-1874-lld-new-lld-project-spreadsheet-formula-engine-pyt`
- allowed files: `02-lld-projects/spreadsheet-formula-engine/python/v3-optimized/`; `02-lld-projects/spreadsheet-formula-engine/python/tests/`
- goal: Optimized structure with a measured micro-benchmark in the test file.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/spreadsheet-formula-engine/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project spreadsheet-formula-engine: Python v3-optimized`

### AT-1875: LLD: New LLD project spreadsheet-formula-engine: Java v1-basic

- id: AT-1875
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-1869..AT-1874
- branch: `agent-task/at-1875-lld-new-lld-project-spreadsheet-formula-engine-jav`
- allowed files: `02-lld-projects/spreadsheet-formula-engine/java/v1-basic/`; `02-lld-projects/spreadsheet-formula-engine/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project spreadsheet-formula-engine: Java v1-basic`

### AT-1876: LLD: New LLD project spreadsheet-formula-engine: Java v2-extended

- id: AT-1876
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1869..AT-1875
- branch: `agent-task/at-1876-lld-new-lld-project-spreadsheet-formula-engine-jav`
- allowed files: `02-lld-projects/spreadsheet-formula-engine/java/v2-extended/`; `02-lld-projects/spreadsheet-formula-engine/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project spreadsheet-formula-engine: Java v2-extended`

### AT-1877: LLD: New LLD project spreadsheet-formula-engine: Java v3-optimized

- id: AT-1877
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1869..AT-1876
- branch: `agent-task/at-1877-lld-new-lld-project-spreadsheet-formula-engine-jav`
- allowed files: `02-lld-projects/spreadsheet-formula-engine/java/v3-optimized/`; `02-lld-projects/spreadsheet-formula-engine/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project spreadsheet-formula-engine: Java v3-optimized`

### AT-1878: LLD: New LLD project thread-pool-executor: core docs

- id: AT-1878
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-1878-lld-new-lld-project-thread-pool-executor-core-docs`
- allowed files: `02-lld-projects/thread-pool-executor/PROBLEM.md`; `02-lld-projects/thread-pool-executor/APPROACH.md`; `02-lld-projects/thread-pool-executor/DESIGN.md`
- goal: Create the folder with PROBLEM.md, APPROACH.md, DESIGN.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project thread-pool-executor: core docs`

### AT-1879: LLD: New LLD project thread-pool-executor: remaining docs

- id: AT-1879
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-1787, AT-1878
- branch: `agent-task/at-1879-lld-new-lld-project-thread-pool-executor-remaining`
- allowed files: `02-lld-projects/thread-pool-executor/STRONG-ANSWER.md`; `02-lld-projects/thread-pool-executor/PITFALLS.md`; `02-lld-projects/thread-pool-executor/FOLLOW-UPS.md`; `02-lld-projects/thread-pool-executor/RUBRIC.md`; `02-lld-projects/thread-pool-executor/CODE-WALKTHROUGH.md`
- goal: Write STRONG-ANSWER.md, PITFALLS.md, FOLLOW-UPS.md, RUBRIC.md, CODE-WALKTHROUGH.md.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project thread-pool-executor: remaining docs`

### AT-1880: LLD: New LLD project thread-pool-executor: diagrams

- id: AT-1880
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, all AT-1878..AT-1879
- branch: `agent-task/at-1880-lld-new-lld-project-thread-pool-executor-diagrams`
- allowed files: `02-lld-projects/thread-pool-executor/diagrams/*.mmd`; `02-lld-projects/thread-pool-executor/DESIGN.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project thread-pool-executor: diagrams`

### AT-1881: LLD: New LLD project thread-pool-executor: Python v1-basic with tests

- id: AT-1881
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-1878..AT-1880
- branch: `agent-task/at-1881-lld-new-lld-project-thread-pool-executor-python-v1`
- allowed files: `02-lld-projects/thread-pool-executor/python/v1-basic/`; `02-lld-projects/thread-pool-executor/python/tests/`
- goal: Minimal correct implementation plus tests.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/thread-pool-executor/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project thread-pool-executor: Python v1-basic with tests`

### AT-1882: LLD: New LLD project thread-pool-executor: Python v2-extended

- id: AT-1882
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1878..AT-1881
- branch: `agent-task/at-1882-lld-new-lld-project-thread-pool-executor-python-v2`
- allowed files: `02-lld-projects/thread-pool-executor/python/v2-extended/`; `02-lld-projects/thread-pool-executor/python/tests/`
- goal: Concurrency, limits and failure handling named in PITFALLS.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/thread-pool-executor/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project thread-pool-executor: Python v2-extended`

### AT-1883: LLD: New LLD project thread-pool-executor: Python v3-optimized

- id: AT-1883
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1878..AT-1882
- branch: `agent-task/at-1883-lld-new-lld-project-thread-pool-executor-python-v3`
- allowed files: `02-lld-projects/thread-pool-executor/python/v3-optimized/`; `02-lld-projects/thread-pool-executor/python/tests/`
- goal: Optimized structure with a measured micro-benchmark in the test file.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/thread-pool-executor/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project thread-pool-executor: Python v3-optimized`

### AT-1884: LLD: New LLD project thread-pool-executor: Java v1-basic

- id: AT-1884
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-1878..AT-1883
- branch: `agent-task/at-1884-lld-new-lld-project-thread-pool-executor-java-v1-b`
- allowed files: `02-lld-projects/thread-pool-executor/java/v1-basic/`; `02-lld-projects/thread-pool-executor/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project thread-pool-executor: Java v1-basic`

### AT-1885: LLD: New LLD project thread-pool-executor: Java v2-extended

- id: AT-1885
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1878..AT-1884
- branch: `agent-task/at-1885-lld-new-lld-project-thread-pool-executor-java-v2-e`
- allowed files: `02-lld-projects/thread-pool-executor/java/v2-extended/`; `02-lld-projects/thread-pool-executor/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project thread-pool-executor: Java v2-extended`

### AT-1886: LLD: New LLD project thread-pool-executor: Java v3-optimized

- id: AT-1886
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1878..AT-1885
- branch: `agent-task/at-1886-lld-new-lld-project-thread-pool-executor-java-v3-o`
- allowed files: `02-lld-projects/thread-pool-executor/java/v3-optimized/`; `02-lld-projects/thread-pool-executor/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project thread-pool-executor: Java v3-optimized`

### AT-1887: LLD: New LLD project connection-pool: core docs

- id: AT-1887
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-1887-lld-new-lld-project-connection-pool-core-docs`
- allowed files: `02-lld-projects/connection-pool/PROBLEM.md`; `02-lld-projects/connection-pool/APPROACH.md`; `02-lld-projects/connection-pool/DESIGN.md`
- goal: Create the folder with PROBLEM.md, APPROACH.md, DESIGN.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project connection-pool: core docs`

### AT-1888: LLD: New LLD project connection-pool: remaining docs

- id: AT-1888
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-1787, AT-1887
- branch: `agent-task/at-1888-lld-new-lld-project-connection-pool-remaining-docs`
- allowed files: `02-lld-projects/connection-pool/STRONG-ANSWER.md`; `02-lld-projects/connection-pool/PITFALLS.md`; `02-lld-projects/connection-pool/FOLLOW-UPS.md`; `02-lld-projects/connection-pool/RUBRIC.md`; `02-lld-projects/connection-pool/CODE-WALKTHROUGH.md`
- goal: Write STRONG-ANSWER.md, PITFALLS.md, FOLLOW-UPS.md, RUBRIC.md, CODE-WALKTHROUGH.md.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project connection-pool: remaining docs`

### AT-1889: LLD: New LLD project connection-pool: diagrams

- id: AT-1889
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, all AT-1887..AT-1888
- branch: `agent-task/at-1889-lld-new-lld-project-connection-pool-diagrams`
- allowed files: `02-lld-projects/connection-pool/diagrams/*.mmd`; `02-lld-projects/connection-pool/DESIGN.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project connection-pool: diagrams`

### AT-1890: LLD: New LLD project connection-pool: Python v1-basic with tests

- id: AT-1890
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-1887..AT-1889
- branch: `agent-task/at-1890-lld-new-lld-project-connection-pool-python-v1-basi`
- allowed files: `02-lld-projects/connection-pool/python/v1-basic/`; `02-lld-projects/connection-pool/python/tests/`
- goal: Minimal correct implementation plus tests.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/connection-pool/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project connection-pool: Python v1-basic with tests`

### AT-1891: LLD: New LLD project connection-pool: Python v2-extended

- id: AT-1891
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1887..AT-1890
- branch: `agent-task/at-1891-lld-new-lld-project-connection-pool-python-v2-exte`
- allowed files: `02-lld-projects/connection-pool/python/v2-extended/`; `02-lld-projects/connection-pool/python/tests/`
- goal: Concurrency, limits and failure handling named in PITFALLS.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/connection-pool/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project connection-pool: Python v2-extended`

### AT-1892: LLD: New LLD project connection-pool: Python v3-optimized

- id: AT-1892
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1887..AT-1891
- branch: `agent-task/at-1892-lld-new-lld-project-connection-pool-python-v3-opti`
- allowed files: `02-lld-projects/connection-pool/python/v3-optimized/`; `02-lld-projects/connection-pool/python/tests/`
- goal: Optimized structure with a measured micro-benchmark in the test file.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/connection-pool/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project connection-pool: Python v3-optimized`

### AT-1893: LLD: New LLD project connection-pool: Java v1-basic

- id: AT-1893
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-1887..AT-1892
- branch: `agent-task/at-1893-lld-new-lld-project-connection-pool-java-v1-basic`
- allowed files: `02-lld-projects/connection-pool/java/v1-basic/`; `02-lld-projects/connection-pool/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project connection-pool: Java v1-basic`

### AT-1894: LLD: New LLD project connection-pool: Java v2-extended

- id: AT-1894
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1887..AT-1893
- branch: `agent-task/at-1894-lld-new-lld-project-connection-pool-java-v2-extend`
- allowed files: `02-lld-projects/connection-pool/java/v2-extended/`; `02-lld-projects/connection-pool/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project connection-pool: Java v2-extended`

### AT-1895: LLD: New LLD project connection-pool: Java v3-optimized

- id: AT-1895
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1887..AT-1894
- branch: `agent-task/at-1895-lld-new-lld-project-connection-pool-java-v3-optimi`
- allowed files: `02-lld-projects/connection-pool/java/v3-optimized/`; `02-lld-projects/connection-pool/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project connection-pool: Java v3-optimized`

### AT-1896: LLD: New LLD project bloom-filter-library: core docs

- id: AT-1896
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-1896-lld-new-lld-project-bloom-filter-library-core-docs`
- allowed files: `02-lld-projects/bloom-filter-library/PROBLEM.md`; `02-lld-projects/bloom-filter-library/APPROACH.md`; `02-lld-projects/bloom-filter-library/DESIGN.md`
- goal: Create the folder with PROBLEM.md, APPROACH.md, DESIGN.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project bloom-filter-library: core docs`

### AT-1897: LLD: New LLD project bloom-filter-library: remaining docs

- id: AT-1897
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-1787, AT-1896
- branch: `agent-task/at-1897-lld-new-lld-project-bloom-filter-library-remaining`
- allowed files: `02-lld-projects/bloom-filter-library/STRONG-ANSWER.md`; `02-lld-projects/bloom-filter-library/PITFALLS.md`; `02-lld-projects/bloom-filter-library/FOLLOW-UPS.md`; `02-lld-projects/bloom-filter-library/RUBRIC.md`; `02-lld-projects/bloom-filter-library/CODE-WALKTHROUGH.md`
- goal: Write STRONG-ANSWER.md, PITFALLS.md, FOLLOW-UPS.md, RUBRIC.md, CODE-WALKTHROUGH.md.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project bloom-filter-library: remaining docs`

### AT-1898: LLD: New LLD project bloom-filter-library: diagrams

- id: AT-1898
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, all AT-1896..AT-1897
- branch: `agent-task/at-1898-lld-new-lld-project-bloom-filter-library-diagrams`
- allowed files: `02-lld-projects/bloom-filter-library/diagrams/*.mmd`; `02-lld-projects/bloom-filter-library/DESIGN.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project bloom-filter-library: diagrams`

### AT-1899: LLD: New LLD project bloom-filter-library: Python v1-basic with tests

- id: AT-1899
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-1896..AT-1898
- branch: `agent-task/at-1899-lld-new-lld-project-bloom-filter-library-python-v1`
- allowed files: `02-lld-projects/bloom-filter-library/python/v1-basic/`; `02-lld-projects/bloom-filter-library/python/tests/`
- goal: Minimal correct implementation plus tests.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/bloom-filter-library/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project bloom-filter-library: Python v1-basic with tests`

### AT-1900: LLD: New LLD project bloom-filter-library: Python v2-extended

- id: AT-1900
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1896..AT-1899
- branch: `agent-task/at-1900-lld-new-lld-project-bloom-filter-library-python-v2`
- allowed files: `02-lld-projects/bloom-filter-library/python/v2-extended/`; `02-lld-projects/bloom-filter-library/python/tests/`
- goal: Concurrency, limits and failure handling named in PITFALLS.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/bloom-filter-library/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project bloom-filter-library: Python v2-extended`

### AT-1901: LLD: New LLD project bloom-filter-library: Python v3-optimized

- id: AT-1901
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1896..AT-1900
- branch: `agent-task/at-1901-lld-new-lld-project-bloom-filter-library-python-v3`
- allowed files: `02-lld-projects/bloom-filter-library/python/v3-optimized/`; `02-lld-projects/bloom-filter-library/python/tests/`
- goal: Optimized structure with a measured micro-benchmark in the test file.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/bloom-filter-library/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project bloom-filter-library: Python v3-optimized`

### AT-1902: LLD: New LLD project bloom-filter-library: Java v1-basic

- id: AT-1902
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-1896..AT-1901
- branch: `agent-task/at-1902-lld-new-lld-project-bloom-filter-library-java-v1-b`
- allowed files: `02-lld-projects/bloom-filter-library/java/v1-basic/`; `02-lld-projects/bloom-filter-library/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project bloom-filter-library: Java v1-basic`

### AT-1903: LLD: New LLD project bloom-filter-library: Java v2-extended

- id: AT-1903
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1896..AT-1902
- branch: `agent-task/at-1903-lld-new-lld-project-bloom-filter-library-java-v2-e`
- allowed files: `02-lld-projects/bloom-filter-library/java/v2-extended/`; `02-lld-projects/bloom-filter-library/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project bloom-filter-library: Java v2-extended`

### AT-1904: LLD: New LLD project bloom-filter-library: Java v3-optimized

- id: AT-1904
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1896..AT-1903
- branch: `agent-task/at-1904-lld-new-lld-project-bloom-filter-library-java-v3-o`
- allowed files: `02-lld-projects/bloom-filter-library/java/v3-optimized/`; `02-lld-projects/bloom-filter-library/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project bloom-filter-library: Java v3-optimized`

### AT-1905: LLD: New LLD project consistent-hash-ring: core docs

- id: AT-1905
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-1905-lld-new-lld-project-consistent-hash-ring-core-docs`
- allowed files: `02-lld-projects/consistent-hash-ring/PROBLEM.md`; `02-lld-projects/consistent-hash-ring/APPROACH.md`; `02-lld-projects/consistent-hash-ring/DESIGN.md`
- goal: Create the folder with PROBLEM.md, APPROACH.md, DESIGN.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project consistent-hash-ring: core docs`

### AT-1906: LLD: New LLD project consistent-hash-ring: remaining docs

- id: AT-1906
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-1787, AT-1905
- branch: `agent-task/at-1906-lld-new-lld-project-consistent-hash-ring-remaining`
- allowed files: `02-lld-projects/consistent-hash-ring/STRONG-ANSWER.md`; `02-lld-projects/consistent-hash-ring/PITFALLS.md`; `02-lld-projects/consistent-hash-ring/FOLLOW-UPS.md`; `02-lld-projects/consistent-hash-ring/RUBRIC.md`; `02-lld-projects/consistent-hash-ring/CODE-WALKTHROUGH.md`
- goal: Write STRONG-ANSWER.md, PITFALLS.md, FOLLOW-UPS.md, RUBRIC.md, CODE-WALKTHROUGH.md.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project consistent-hash-ring: remaining docs`

### AT-1907: LLD: New LLD project consistent-hash-ring: diagrams

- id: AT-1907
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, all AT-1905..AT-1906
- branch: `agent-task/at-1907-lld-new-lld-project-consistent-hash-ring-diagrams`
- allowed files: `02-lld-projects/consistent-hash-ring/diagrams/*.mmd`; `02-lld-projects/consistent-hash-ring/DESIGN.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project consistent-hash-ring: diagrams`

### AT-1908: LLD: New LLD project consistent-hash-ring: Python v1-basic with tests

- id: AT-1908
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-1905..AT-1907
- branch: `agent-task/at-1908-lld-new-lld-project-consistent-hash-ring-python-v1`
- allowed files: `02-lld-projects/consistent-hash-ring/python/v1-basic/`; `02-lld-projects/consistent-hash-ring/python/tests/`
- goal: Minimal correct implementation plus tests.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/consistent-hash-ring/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project consistent-hash-ring: Python v1-basic with tests`

### AT-1909: LLD: New LLD project consistent-hash-ring: Python v2-extended

- id: AT-1909
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1905..AT-1908
- branch: `agent-task/at-1909-lld-new-lld-project-consistent-hash-ring-python-v2`
- allowed files: `02-lld-projects/consistent-hash-ring/python/v2-extended/`; `02-lld-projects/consistent-hash-ring/python/tests/`
- goal: Concurrency, limits and failure handling named in PITFALLS.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/consistent-hash-ring/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project consistent-hash-ring: Python v2-extended`

### AT-1910: LLD: New LLD project consistent-hash-ring: Python v3-optimized

- id: AT-1910
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1905..AT-1909
- branch: `agent-task/at-1910-lld-new-lld-project-consistent-hash-ring-python-v3`
- allowed files: `02-lld-projects/consistent-hash-ring/python/v3-optimized/`; `02-lld-projects/consistent-hash-ring/python/tests/`
- goal: Optimized structure with a measured micro-benchmark in the test file.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/consistent-hash-ring/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project consistent-hash-ring: Python v3-optimized`

### AT-1911: LLD: New LLD project consistent-hash-ring: Java v1-basic

- id: AT-1911
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-1905..AT-1910
- branch: `agent-task/at-1911-lld-new-lld-project-consistent-hash-ring-java-v1-b`
- allowed files: `02-lld-projects/consistent-hash-ring/java/v1-basic/`; `02-lld-projects/consistent-hash-ring/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project consistent-hash-ring: Java v1-basic`

### AT-1912: LLD: New LLD project consistent-hash-ring: Java v2-extended

- id: AT-1912
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1905..AT-1911
- branch: `agent-task/at-1912-lld-new-lld-project-consistent-hash-ring-java-v2-e`
- allowed files: `02-lld-projects/consistent-hash-ring/java/v2-extended/`; `02-lld-projects/consistent-hash-ring/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project consistent-hash-ring: Java v2-extended`

### AT-1913: LLD: New LLD project consistent-hash-ring: Java v3-optimized

- id: AT-1913
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1905..AT-1912
- branch: `agent-task/at-1913-lld-new-lld-project-consistent-hash-ring-java-v3-o`
- allowed files: `02-lld-projects/consistent-hash-ring/java/v3-optimized/`; `02-lld-projects/consistent-hash-ring/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project consistent-hash-ring: Java v3-optimized`

### AT-1914: LLD: New LLD project in-memory-sql-engine: core docs

- id: AT-1914
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-1914-lld-new-lld-project-in-memory-sql-engine-core-docs`
- allowed files: `02-lld-projects/in-memory-sql-engine/PROBLEM.md`; `02-lld-projects/in-memory-sql-engine/APPROACH.md`; `02-lld-projects/in-memory-sql-engine/DESIGN.md`
- goal: Create the folder with PROBLEM.md, APPROACH.md, DESIGN.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project in-memory-sql-engine: core docs`

### AT-1915: LLD: New LLD project in-memory-sql-engine: remaining docs

- id: AT-1915
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-1787, AT-1914
- branch: `agent-task/at-1915-lld-new-lld-project-in-memory-sql-engine-remaining`
- allowed files: `02-lld-projects/in-memory-sql-engine/STRONG-ANSWER.md`; `02-lld-projects/in-memory-sql-engine/PITFALLS.md`; `02-lld-projects/in-memory-sql-engine/FOLLOW-UPS.md`; `02-lld-projects/in-memory-sql-engine/RUBRIC.md`; `02-lld-projects/in-memory-sql-engine/CODE-WALKTHROUGH.md`
- goal: Write STRONG-ANSWER.md, PITFALLS.md, FOLLOW-UPS.md, RUBRIC.md, CODE-WALKTHROUGH.md.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project in-memory-sql-engine: remaining docs`

### AT-1916: LLD: New LLD project in-memory-sql-engine: diagrams

- id: AT-1916
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, all AT-1914..AT-1915
- branch: `agent-task/at-1916-lld-new-lld-project-in-memory-sql-engine-diagrams`
- allowed files: `02-lld-projects/in-memory-sql-engine/diagrams/*.mmd`; `02-lld-projects/in-memory-sql-engine/DESIGN.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project in-memory-sql-engine: diagrams`

### AT-1917: LLD: New LLD project in-memory-sql-engine: Python v1-basic with tests

- id: AT-1917
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-1914..AT-1916
- branch: `agent-task/at-1917-lld-new-lld-project-in-memory-sql-engine-python-v1`
- allowed files: `02-lld-projects/in-memory-sql-engine/python/v1-basic/`; `02-lld-projects/in-memory-sql-engine/python/tests/`
- goal: Minimal correct implementation plus tests.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/in-memory-sql-engine/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project in-memory-sql-engine: Python v1-basic with tests`

### AT-1918: LLD: New LLD project in-memory-sql-engine: Python v2-extended

- id: AT-1918
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1914..AT-1917
- branch: `agent-task/at-1918-lld-new-lld-project-in-memory-sql-engine-python-v2`
- allowed files: `02-lld-projects/in-memory-sql-engine/python/v2-extended/`; `02-lld-projects/in-memory-sql-engine/python/tests/`
- goal: Concurrency, limits and failure handling named in PITFALLS.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/in-memory-sql-engine/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project in-memory-sql-engine: Python v2-extended`

### AT-1919: LLD: New LLD project in-memory-sql-engine: Python v3-optimized

- id: AT-1919
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1914..AT-1918
- branch: `agent-task/at-1919-lld-new-lld-project-in-memory-sql-engine-python-v3`
- allowed files: `02-lld-projects/in-memory-sql-engine/python/v3-optimized/`; `02-lld-projects/in-memory-sql-engine/python/tests/`
- goal: Optimized structure with a measured micro-benchmark in the test file.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/in-memory-sql-engine/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project in-memory-sql-engine: Python v3-optimized`

### AT-1920: LLD: New LLD project in-memory-sql-engine: Java v1-basic

- id: AT-1920
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-1914..AT-1919
- branch: `agent-task/at-1920-lld-new-lld-project-in-memory-sql-engine-java-v1-b`
- allowed files: `02-lld-projects/in-memory-sql-engine/java/v1-basic/`; `02-lld-projects/in-memory-sql-engine/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project in-memory-sql-engine: Java v1-basic`

### AT-1921: LLD: New LLD project in-memory-sql-engine: Java v2-extended

- id: AT-1921
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1914..AT-1920
- branch: `agent-task/at-1921-lld-new-lld-project-in-memory-sql-engine-java-v2-e`
- allowed files: `02-lld-projects/in-memory-sql-engine/java/v2-extended/`; `02-lld-projects/in-memory-sql-engine/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project in-memory-sql-engine: Java v2-extended`

### AT-1922: LLD: New LLD project in-memory-sql-engine: Java v3-optimized

- id: AT-1922
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1914..AT-1921
- branch: `agent-task/at-1922-lld-new-lld-project-in-memory-sql-engine-java-v3-o`
- allowed files: `02-lld-projects/in-memory-sql-engine/java/v3-optimized/`; `02-lld-projects/in-memory-sql-engine/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project in-memory-sql-engine: Java v3-optimized`

### AT-1923: LLD: New LLD project cron-expression-scheduler: core docs

- id: AT-1923
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-1923-lld-new-lld-project-cron-expression-scheduler-core`
- allowed files: `02-lld-projects/cron-expression-scheduler/PROBLEM.md`; `02-lld-projects/cron-expression-scheduler/APPROACH.md`; `02-lld-projects/cron-expression-scheduler/DESIGN.md`
- goal: Create the folder with PROBLEM.md, APPROACH.md, DESIGN.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project cron-expression-scheduler: core docs`

### AT-1924: LLD: New LLD project cron-expression-scheduler: remaining docs

- id: AT-1924
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-1787, AT-1923
- branch: `agent-task/at-1924-lld-new-lld-project-cron-expression-scheduler-rema`
- allowed files: `02-lld-projects/cron-expression-scheduler/STRONG-ANSWER.md`; `02-lld-projects/cron-expression-scheduler/PITFALLS.md`; `02-lld-projects/cron-expression-scheduler/FOLLOW-UPS.md`; `02-lld-projects/cron-expression-scheduler/RUBRIC.md`; `02-lld-projects/cron-expression-scheduler/CODE-WALKTHROUGH.md`
- goal: Write STRONG-ANSWER.md, PITFALLS.md, FOLLOW-UPS.md, RUBRIC.md, CODE-WALKTHROUGH.md.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project cron-expression-scheduler: remaining docs`

### AT-1925: LLD: New LLD project cron-expression-scheduler: diagrams

- id: AT-1925
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, all AT-1923..AT-1924
- branch: `agent-task/at-1925-lld-new-lld-project-cron-expression-scheduler-diag`
- allowed files: `02-lld-projects/cron-expression-scheduler/diagrams/*.mmd`; `02-lld-projects/cron-expression-scheduler/DESIGN.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project cron-expression-scheduler: diagrams`

### AT-1926: LLD: New LLD project cron-expression-scheduler: Python v1-basic with tests

- id: AT-1926
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-1923..AT-1925
- branch: `agent-task/at-1926-lld-new-lld-project-cron-expression-scheduler-pyth`
- allowed files: `02-lld-projects/cron-expression-scheduler/python/v1-basic/`; `02-lld-projects/cron-expression-scheduler/python/tests/`
- goal: Minimal correct implementation plus tests.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/cron-expression-scheduler/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project cron-expression-scheduler: Python v1-basic with tests`

### AT-1927: LLD: New LLD project cron-expression-scheduler: Python v2-extended

- id: AT-1927
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1923..AT-1926
- branch: `agent-task/at-1927-lld-new-lld-project-cron-expression-scheduler-pyth`
- allowed files: `02-lld-projects/cron-expression-scheduler/python/v2-extended/`; `02-lld-projects/cron-expression-scheduler/python/tests/`
- goal: Concurrency, limits and failure handling named in PITFALLS.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/cron-expression-scheduler/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project cron-expression-scheduler: Python v2-extended`

### AT-1928: LLD: New LLD project cron-expression-scheduler: Python v3-optimized

- id: AT-1928
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1923..AT-1927
- branch: `agent-task/at-1928-lld-new-lld-project-cron-expression-scheduler-pyth`
- allowed files: `02-lld-projects/cron-expression-scheduler/python/v3-optimized/`; `02-lld-projects/cron-expression-scheduler/python/tests/`
- goal: Optimized structure with a measured micro-benchmark in the test file.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/cron-expression-scheduler/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project cron-expression-scheduler: Python v3-optimized`

### AT-1929: LLD: New LLD project cron-expression-scheduler: Java v1-basic

- id: AT-1929
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-1923..AT-1928
- branch: `agent-task/at-1929-lld-new-lld-project-cron-expression-scheduler-java`
- allowed files: `02-lld-projects/cron-expression-scheduler/java/v1-basic/`; `02-lld-projects/cron-expression-scheduler/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project cron-expression-scheduler: Java v1-basic`

### AT-1930: LLD: New LLD project cron-expression-scheduler: Java v2-extended

- id: AT-1930
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1923..AT-1929
- branch: `agent-task/at-1930-lld-new-lld-project-cron-expression-scheduler-java`
- allowed files: `02-lld-projects/cron-expression-scheduler/java/v2-extended/`; `02-lld-projects/cron-expression-scheduler/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project cron-expression-scheduler: Java v2-extended`

### AT-1931: LLD: New LLD project cron-expression-scheduler: Java v3-optimized

- id: AT-1931
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1923..AT-1930
- branch: `agent-task/at-1931-lld-new-lld-project-cron-expression-scheduler-java`
- allowed files: `02-lld-projects/cron-expression-scheduler/java/v3-optimized/`; `02-lld-projects/cron-expression-scheduler/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project cron-expression-scheduler: Java v3-optimized`

### AT-1932: LLD: New LLD project stock-portfolio-tracker: core docs

- id: AT-1932
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-1932-lld-new-lld-project-stock-portfolio-tracker-core-d`
- allowed files: `02-lld-projects/stock-portfolio-tracker/PROBLEM.md`; `02-lld-projects/stock-portfolio-tracker/APPROACH.md`; `02-lld-projects/stock-portfolio-tracker/DESIGN.md`
- goal: Create the folder with PROBLEM.md, APPROACH.md, DESIGN.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project stock-portfolio-tracker: core docs`

### AT-1933: LLD: New LLD project stock-portfolio-tracker: remaining docs

- id: AT-1933
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-1787, AT-1932
- branch: `agent-task/at-1933-lld-new-lld-project-stock-portfolio-tracker-remain`
- allowed files: `02-lld-projects/stock-portfolio-tracker/STRONG-ANSWER.md`; `02-lld-projects/stock-portfolio-tracker/PITFALLS.md`; `02-lld-projects/stock-portfolio-tracker/FOLLOW-UPS.md`; `02-lld-projects/stock-portfolio-tracker/RUBRIC.md`; `02-lld-projects/stock-portfolio-tracker/CODE-WALKTHROUGH.md`
- goal: Write STRONG-ANSWER.md, PITFALLS.md, FOLLOW-UPS.md, RUBRIC.md, CODE-WALKTHROUGH.md.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project stock-portfolio-tracker: remaining docs`

### AT-1934: LLD: New LLD project stock-portfolio-tracker: diagrams

- id: AT-1934
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, all AT-1932..AT-1933
- branch: `agent-task/at-1934-lld-new-lld-project-stock-portfolio-tracker-diagra`
- allowed files: `02-lld-projects/stock-portfolio-tracker/diagrams/*.mmd`; `02-lld-projects/stock-portfolio-tracker/DESIGN.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project stock-portfolio-tracker: diagrams`

### AT-1935: LLD: New LLD project stock-portfolio-tracker: Python v1-basic with tests

- id: AT-1935
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-1932..AT-1934
- branch: `agent-task/at-1935-lld-new-lld-project-stock-portfolio-tracker-python`
- allowed files: `02-lld-projects/stock-portfolio-tracker/python/v1-basic/`; `02-lld-projects/stock-portfolio-tracker/python/tests/`
- goal: Minimal correct implementation plus tests.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/stock-portfolio-tracker/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project stock-portfolio-tracker: Python v1-basic with tests`

### AT-1936: LLD: New LLD project stock-portfolio-tracker: Python v2-extended

- id: AT-1936
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1932..AT-1935
- branch: `agent-task/at-1936-lld-new-lld-project-stock-portfolio-tracker-python`
- allowed files: `02-lld-projects/stock-portfolio-tracker/python/v2-extended/`; `02-lld-projects/stock-portfolio-tracker/python/tests/`
- goal: Concurrency, limits and failure handling named in PITFALLS.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/stock-portfolio-tracker/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project stock-portfolio-tracker: Python v2-extended`

### AT-1937: LLD: New LLD project stock-portfolio-tracker: Python v3-optimized

- id: AT-1937
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1932..AT-1936
- branch: `agent-task/at-1937-lld-new-lld-project-stock-portfolio-tracker-python`
- allowed files: `02-lld-projects/stock-portfolio-tracker/python/v3-optimized/`; `02-lld-projects/stock-portfolio-tracker/python/tests/`
- goal: Optimized structure with a measured micro-benchmark in the test file.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/stock-portfolio-tracker/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project stock-portfolio-tracker: Python v3-optimized`

### AT-1938: LLD: New LLD project stock-portfolio-tracker: Java v1-basic

- id: AT-1938
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-1932..AT-1937
- branch: `agent-task/at-1938-lld-new-lld-project-stock-portfolio-tracker-java-v`
- allowed files: `02-lld-projects/stock-portfolio-tracker/java/v1-basic/`; `02-lld-projects/stock-portfolio-tracker/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project stock-portfolio-tracker: Java v1-basic`

### AT-1939: LLD: New LLD project stock-portfolio-tracker: Java v2-extended

- id: AT-1939
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1932..AT-1938
- branch: `agent-task/at-1939-lld-new-lld-project-stock-portfolio-tracker-java-v`
- allowed files: `02-lld-projects/stock-portfolio-tracker/java/v2-extended/`; `02-lld-projects/stock-portfolio-tracker/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project stock-portfolio-tracker: Java v2-extended`

### AT-1940: LLD: New LLD project stock-portfolio-tracker: Java v3-optimized

- id: AT-1940
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1932..AT-1939
- branch: `agent-task/at-1940-lld-new-lld-project-stock-portfolio-tracker-java-v`
- allowed files: `02-lld-projects/stock-portfolio-tracker/java/v3-optimized/`; `02-lld-projects/stock-portfolio-tracker/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project stock-portfolio-tracker: Java v3-optimized`

### AT-1941: LLD: New LLD project file-sharing-permissions: core docs

- id: AT-1941
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-1941-lld-new-lld-project-file-sharing-permissions-core`
- allowed files: `02-lld-projects/file-sharing-permissions/PROBLEM.md`; `02-lld-projects/file-sharing-permissions/APPROACH.md`; `02-lld-projects/file-sharing-permissions/DESIGN.md`
- goal: Create the folder with PROBLEM.md, APPROACH.md, DESIGN.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project file-sharing-permissions: core docs`

### AT-1942: LLD: New LLD project file-sharing-permissions: remaining docs

- id: AT-1942
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-1787, AT-1941
- branch: `agent-task/at-1942-lld-new-lld-project-file-sharing-permissions-remai`
- allowed files: `02-lld-projects/file-sharing-permissions/STRONG-ANSWER.md`; `02-lld-projects/file-sharing-permissions/PITFALLS.md`; `02-lld-projects/file-sharing-permissions/FOLLOW-UPS.md`; `02-lld-projects/file-sharing-permissions/RUBRIC.md`; `02-lld-projects/file-sharing-permissions/CODE-WALKTHROUGH.md`
- goal: Write STRONG-ANSWER.md, PITFALLS.md, FOLLOW-UPS.md, RUBRIC.md, CODE-WALKTHROUGH.md.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project file-sharing-permissions: remaining docs`

### AT-1943: LLD: New LLD project file-sharing-permissions: diagrams

- id: AT-1943
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, all AT-1941..AT-1942
- branch: `agent-task/at-1943-lld-new-lld-project-file-sharing-permissions-diagr`
- allowed files: `02-lld-projects/file-sharing-permissions/diagrams/*.mmd`; `02-lld-projects/file-sharing-permissions/DESIGN.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project file-sharing-permissions: diagrams`

### AT-1944: LLD: New LLD project file-sharing-permissions: Python v1-basic with tests

- id: AT-1944
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-1941..AT-1943
- branch: `agent-task/at-1944-lld-new-lld-project-file-sharing-permissions-pytho`
- allowed files: `02-lld-projects/file-sharing-permissions/python/v1-basic/`; `02-lld-projects/file-sharing-permissions/python/tests/`
- goal: Minimal correct implementation plus tests.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/file-sharing-permissions/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project file-sharing-permissions: Python v1-basic with tests`

### AT-1945: LLD: New LLD project file-sharing-permissions: Python v2-extended

- id: AT-1945
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1941..AT-1944
- branch: `agent-task/at-1945-lld-new-lld-project-file-sharing-permissions-pytho`
- allowed files: `02-lld-projects/file-sharing-permissions/python/v2-extended/`; `02-lld-projects/file-sharing-permissions/python/tests/`
- goal: Concurrency, limits and failure handling named in PITFALLS.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/file-sharing-permissions/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project file-sharing-permissions: Python v2-extended`

### AT-1946: LLD: New LLD project file-sharing-permissions: Python v3-optimized

- id: AT-1946
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1941..AT-1945
- branch: `agent-task/at-1946-lld-new-lld-project-file-sharing-permissions-pytho`
- allowed files: `02-lld-projects/file-sharing-permissions/python/v3-optimized/`; `02-lld-projects/file-sharing-permissions/python/tests/`
- goal: Optimized structure with a measured micro-benchmark in the test file.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/file-sharing-permissions/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project file-sharing-permissions: Python v3-optimized`

### AT-1947: LLD: New LLD project file-sharing-permissions: Java v1-basic

- id: AT-1947
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-1941..AT-1946
- branch: `agent-task/at-1947-lld-new-lld-project-file-sharing-permissions-java`
- allowed files: `02-lld-projects/file-sharing-permissions/java/v1-basic/`; `02-lld-projects/file-sharing-permissions/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project file-sharing-permissions: Java v1-basic`

### AT-1948: LLD: New LLD project file-sharing-permissions: Java v2-extended

- id: AT-1948
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1941..AT-1947
- branch: `agent-task/at-1948-lld-new-lld-project-file-sharing-permissions-java`
- allowed files: `02-lld-projects/file-sharing-permissions/java/v2-extended/`; `02-lld-projects/file-sharing-permissions/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project file-sharing-permissions: Java v2-extended`

### AT-1949: LLD: New LLD project file-sharing-permissions: Java v3-optimized

- id: AT-1949
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1941..AT-1948
- branch: `agent-task/at-1949-lld-new-lld-project-file-sharing-permissions-java`
- allowed files: `02-lld-projects/file-sharing-permissions/java/v3-optimized/`; `02-lld-projects/file-sharing-permissions/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project file-sharing-permissions: Java v3-optimized`

### AT-1950: LLD: New LLD project text-diff-tool: core docs

- id: AT-1950
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-1950-lld-new-lld-project-text-diff-tool-core-docs`
- allowed files: `02-lld-projects/text-diff-tool/PROBLEM.md`; `02-lld-projects/text-diff-tool/APPROACH.md`; `02-lld-projects/text-diff-tool/DESIGN.md`
- goal: Create the folder with PROBLEM.md, APPROACH.md, DESIGN.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project text-diff-tool: core docs`

### AT-1951: LLD: New LLD project text-diff-tool: remaining docs

- id: AT-1951
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-1787, AT-1950
- branch: `agent-task/at-1951-lld-new-lld-project-text-diff-tool-remaining-docs`
- allowed files: `02-lld-projects/text-diff-tool/STRONG-ANSWER.md`; `02-lld-projects/text-diff-tool/PITFALLS.md`; `02-lld-projects/text-diff-tool/FOLLOW-UPS.md`; `02-lld-projects/text-diff-tool/RUBRIC.md`; `02-lld-projects/text-diff-tool/CODE-WALKTHROUGH.md`
- goal: Write STRONG-ANSWER.md, PITFALLS.md, FOLLOW-UPS.md, RUBRIC.md, CODE-WALKTHROUGH.md.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project text-diff-tool: remaining docs`

### AT-1952: LLD: New LLD project text-diff-tool: diagrams

- id: AT-1952
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, all AT-1950..AT-1951
- branch: `agent-task/at-1952-lld-new-lld-project-text-diff-tool-diagrams`
- allowed files: `02-lld-projects/text-diff-tool/diagrams/*.mmd`; `02-lld-projects/text-diff-tool/DESIGN.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project text-diff-tool: diagrams`

### AT-1953: LLD: New LLD project text-diff-tool: Python v1-basic with tests

- id: AT-1953
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-1950..AT-1952
- branch: `agent-task/at-1953-lld-new-lld-project-text-diff-tool-python-v1-basic`
- allowed files: `02-lld-projects/text-diff-tool/python/v1-basic/`; `02-lld-projects/text-diff-tool/python/tests/`
- goal: Minimal correct implementation plus tests.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/text-diff-tool/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project text-diff-tool: Python v1-basic with tests`

### AT-1954: LLD: New LLD project text-diff-tool: Python v2-extended

- id: AT-1954
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1950..AT-1953
- branch: `agent-task/at-1954-lld-new-lld-project-text-diff-tool-python-v2-exten`
- allowed files: `02-lld-projects/text-diff-tool/python/v2-extended/`; `02-lld-projects/text-diff-tool/python/tests/`
- goal: Concurrency, limits and failure handling named in PITFALLS.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/text-diff-tool/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project text-diff-tool: Python v2-extended`

### AT-1955: LLD: New LLD project text-diff-tool: Python v3-optimized

- id: AT-1955
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1950..AT-1954
- branch: `agent-task/at-1955-lld-new-lld-project-text-diff-tool-python-v3-optim`
- allowed files: `02-lld-projects/text-diff-tool/python/v3-optimized/`; `02-lld-projects/text-diff-tool/python/tests/`
- goal: Optimized structure with a measured micro-benchmark in the test file.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/text-diff-tool/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project text-diff-tool: Python v3-optimized`

### AT-1956: LLD: New LLD project text-diff-tool: Java v1-basic

- id: AT-1956
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-1950..AT-1955
- branch: `agent-task/at-1956-lld-new-lld-project-text-diff-tool-java-v1-basic`
- allowed files: `02-lld-projects/text-diff-tool/java/v1-basic/`; `02-lld-projects/text-diff-tool/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project text-diff-tool: Java v1-basic`

### AT-1957: LLD: New LLD project text-diff-tool: Java v2-extended

- id: AT-1957
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1950..AT-1956
- branch: `agent-task/at-1957-lld-new-lld-project-text-diff-tool-java-v2-extende`
- allowed files: `02-lld-projects/text-diff-tool/java/v2-extended/`; `02-lld-projects/text-diff-tool/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project text-diff-tool: Java v2-extended`

### AT-1958: LLD: New LLD project text-diff-tool: Java v3-optimized

- id: AT-1958
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1950..AT-1957
- branch: `agent-task/at-1958-lld-new-lld-project-text-diff-tool-java-v3-optimiz`
- allowed files: `02-lld-projects/text-diff-tool/java/v3-optimized/`; `02-lld-projects/text-diff-tool/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project text-diff-tool: Java v3-optimized`

### AT-1959: LLD: New LLD project pagination-cursor-library: core docs

- id: AT-1959
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-1959-lld-new-lld-project-pagination-cursor-library-core`
- allowed files: `02-lld-projects/pagination-cursor-library/PROBLEM.md`; `02-lld-projects/pagination-cursor-library/APPROACH.md`; `02-lld-projects/pagination-cursor-library/DESIGN.md`
- goal: Create the folder with PROBLEM.md, APPROACH.md, DESIGN.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project pagination-cursor-library: core docs`

### AT-1960: LLD: New LLD project pagination-cursor-library: remaining docs

- id: AT-1960
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-1787, AT-1959
- branch: `agent-task/at-1960-lld-new-lld-project-pagination-cursor-library-rema`
- allowed files: `02-lld-projects/pagination-cursor-library/STRONG-ANSWER.md`; `02-lld-projects/pagination-cursor-library/PITFALLS.md`; `02-lld-projects/pagination-cursor-library/FOLLOW-UPS.md`; `02-lld-projects/pagination-cursor-library/RUBRIC.md`; `02-lld-projects/pagination-cursor-library/CODE-WALKTHROUGH.md`
- goal: Write STRONG-ANSWER.md, PITFALLS.md, FOLLOW-UPS.md, RUBRIC.md, CODE-WALKTHROUGH.md.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project pagination-cursor-library: remaining docs`

### AT-1961: LLD: New LLD project pagination-cursor-library: diagrams

- id: AT-1961
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, all AT-1959..AT-1960
- branch: `agent-task/at-1961-lld-new-lld-project-pagination-cursor-library-diag`
- allowed files: `02-lld-projects/pagination-cursor-library/diagrams/*.mmd`; `02-lld-projects/pagination-cursor-library/DESIGN.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project pagination-cursor-library: diagrams`

### AT-1962: LLD: New LLD project pagination-cursor-library: Python v1-basic with tests

- id: AT-1962
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-1959..AT-1961
- branch: `agent-task/at-1962-lld-new-lld-project-pagination-cursor-library-pyth`
- allowed files: `02-lld-projects/pagination-cursor-library/python/v1-basic/`; `02-lld-projects/pagination-cursor-library/python/tests/`
- goal: Minimal correct implementation plus tests.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/pagination-cursor-library/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project pagination-cursor-library: Python v1-basic with tests`

### AT-1963: LLD: New LLD project pagination-cursor-library: Python v2-extended

- id: AT-1963
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1959..AT-1962
- branch: `agent-task/at-1963-lld-new-lld-project-pagination-cursor-library-pyth`
- allowed files: `02-lld-projects/pagination-cursor-library/python/v2-extended/`; `02-lld-projects/pagination-cursor-library/python/tests/`
- goal: Concurrency, limits and failure handling named in PITFALLS.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/pagination-cursor-library/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project pagination-cursor-library: Python v2-extended`

### AT-1964: LLD: New LLD project pagination-cursor-library: Python v3-optimized

- id: AT-1964
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1959..AT-1963
- branch: `agent-task/at-1964-lld-new-lld-project-pagination-cursor-library-pyth`
- allowed files: `02-lld-projects/pagination-cursor-library/python/v3-optimized/`; `02-lld-projects/pagination-cursor-library/python/tests/`
- goal: Optimized structure with a measured micro-benchmark in the test file.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/pagination-cursor-library/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project pagination-cursor-library: Python v3-optimized`

### AT-1965: LLD: New LLD project pagination-cursor-library: Java v1-basic

- id: AT-1965
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-1959..AT-1964
- branch: `agent-task/at-1965-lld-new-lld-project-pagination-cursor-library-java`
- allowed files: `02-lld-projects/pagination-cursor-library/java/v1-basic/`; `02-lld-projects/pagination-cursor-library/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project pagination-cursor-library: Java v1-basic`

### AT-1966: LLD: New LLD project pagination-cursor-library: Java v2-extended

- id: AT-1966
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1959..AT-1965
- branch: `agent-task/at-1966-lld-new-lld-project-pagination-cursor-library-java`
- allowed files: `02-lld-projects/pagination-cursor-library/java/v2-extended/`; `02-lld-projects/pagination-cursor-library/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project pagination-cursor-library: Java v2-extended`

### AT-1967: LLD: New LLD project pagination-cursor-library: Java v3-optimized

- id: AT-1967
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1959..AT-1966
- branch: `agent-task/at-1967-lld-new-lld-project-pagination-cursor-library-java`
- allowed files: `02-lld-projects/pagination-cursor-library/java/v3-optimized/`; `02-lld-projects/pagination-cursor-library/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project pagination-cursor-library: Java v3-optimized`

### AT-1968: LLD: New LLD project retry-backoff-library: core docs

- id: AT-1968
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-1968-lld-new-lld-project-retry-backoff-library-core-doc`
- allowed files: `02-lld-projects/retry-backoff-library/PROBLEM.md`; `02-lld-projects/retry-backoff-library/APPROACH.md`; `02-lld-projects/retry-backoff-library/DESIGN.md`
- goal: Create the folder with PROBLEM.md, APPROACH.md, DESIGN.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project retry-backoff-library: core docs`

### AT-1969: LLD: New LLD project retry-backoff-library: remaining docs

- id: AT-1969
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-1787, AT-1968
- branch: `agent-task/at-1969-lld-new-lld-project-retry-backoff-library-remainin`
- allowed files: `02-lld-projects/retry-backoff-library/STRONG-ANSWER.md`; `02-lld-projects/retry-backoff-library/PITFALLS.md`; `02-lld-projects/retry-backoff-library/FOLLOW-UPS.md`; `02-lld-projects/retry-backoff-library/RUBRIC.md`; `02-lld-projects/retry-backoff-library/CODE-WALKTHROUGH.md`
- goal: Write STRONG-ANSWER.md, PITFALLS.md, FOLLOW-UPS.md, RUBRIC.md, CODE-WALKTHROUGH.md.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project retry-backoff-library: remaining docs`

### AT-1970: LLD: New LLD project retry-backoff-library: diagrams

- id: AT-1970
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, all AT-1968..AT-1969
- branch: `agent-task/at-1970-lld-new-lld-project-retry-backoff-library-diagrams`
- allowed files: `02-lld-projects/retry-backoff-library/diagrams/*.mmd`; `02-lld-projects/retry-backoff-library/DESIGN.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project retry-backoff-library: diagrams`

### AT-1971: LLD: New LLD project retry-backoff-library: Python v1-basic with tests

- id: AT-1971
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-1968..AT-1970
- branch: `agent-task/at-1971-lld-new-lld-project-retry-backoff-library-python-v`
- allowed files: `02-lld-projects/retry-backoff-library/python/v1-basic/`; `02-lld-projects/retry-backoff-library/python/tests/`
- goal: Minimal correct implementation plus tests.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/retry-backoff-library/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project retry-backoff-library: Python v1-basic with tests`

### AT-1972: LLD: New LLD project retry-backoff-library: Python v2-extended

- id: AT-1972
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1968..AT-1971
- branch: `agent-task/at-1972-lld-new-lld-project-retry-backoff-library-python-v`
- allowed files: `02-lld-projects/retry-backoff-library/python/v2-extended/`; `02-lld-projects/retry-backoff-library/python/tests/`
- goal: Concurrency, limits and failure handling named in PITFALLS.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/retry-backoff-library/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project retry-backoff-library: Python v2-extended`

### AT-1973: LLD: New LLD project retry-backoff-library: Python v3-optimized

- id: AT-1973
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1968..AT-1972
- branch: `agent-task/at-1973-lld-new-lld-project-retry-backoff-library-python-v`
- allowed files: `02-lld-projects/retry-backoff-library/python/v3-optimized/`; `02-lld-projects/retry-backoff-library/python/tests/`
- goal: Optimized structure with a measured micro-benchmark in the test file.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/retry-backoff-library/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project retry-backoff-library: Python v3-optimized`

### AT-1974: LLD: New LLD project retry-backoff-library: Java v1-basic

- id: AT-1974
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-1968..AT-1973
- branch: `agent-task/at-1974-lld-new-lld-project-retry-backoff-library-java-v1`
- allowed files: `02-lld-projects/retry-backoff-library/java/v1-basic/`; `02-lld-projects/retry-backoff-library/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project retry-backoff-library: Java v1-basic`

### AT-1975: LLD: New LLD project retry-backoff-library: Java v2-extended

- id: AT-1975
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1968..AT-1974
- branch: `agent-task/at-1975-lld-new-lld-project-retry-backoff-library-java-v2`
- allowed files: `02-lld-projects/retry-backoff-library/java/v2-extended/`; `02-lld-projects/retry-backoff-library/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project retry-backoff-library: Java v2-extended`

### AT-1976: LLD: New LLD project retry-backoff-library: Java v3-optimized

- id: AT-1976
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1968..AT-1975
- branch: `agent-task/at-1976-lld-new-lld-project-retry-backoff-library-java-v3`
- allowed files: `02-lld-projects/retry-backoff-library/java/v3-optimized/`; `02-lld-projects/retry-backoff-library/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project retry-backoff-library: Java v3-optimized`

### AT-1977: LLD: New LLD project workflow-engine: core docs

- id: AT-1977
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-1977-lld-new-lld-project-workflow-engine-core-docs`
- allowed files: `02-lld-projects/workflow-engine/PROBLEM.md`; `02-lld-projects/workflow-engine/APPROACH.md`; `02-lld-projects/workflow-engine/DESIGN.md`
- goal: Create the folder with PROBLEM.md, APPROACH.md, DESIGN.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project workflow-engine: core docs`

### AT-1978: LLD: New LLD project workflow-engine: remaining docs

- id: AT-1978
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-1787, AT-1977
- branch: `agent-task/at-1978-lld-new-lld-project-workflow-engine-remaining-docs`
- allowed files: `02-lld-projects/workflow-engine/STRONG-ANSWER.md`; `02-lld-projects/workflow-engine/PITFALLS.md`; `02-lld-projects/workflow-engine/FOLLOW-UPS.md`; `02-lld-projects/workflow-engine/RUBRIC.md`; `02-lld-projects/workflow-engine/CODE-WALKTHROUGH.md`
- goal: Write STRONG-ANSWER.md, PITFALLS.md, FOLLOW-UPS.md, RUBRIC.md, CODE-WALKTHROUGH.md.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project workflow-engine: remaining docs`

### AT-1979: LLD: New LLD project workflow-engine: diagrams

- id: AT-1979
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, all AT-1977..AT-1978
- branch: `agent-task/at-1979-lld-new-lld-project-workflow-engine-diagrams`
- allowed files: `02-lld-projects/workflow-engine/diagrams/*.mmd`; `02-lld-projects/workflow-engine/DESIGN.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project workflow-engine: diagrams`

### AT-1980: LLD: New LLD project workflow-engine: Python v1-basic with tests

- id: AT-1980
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-1977..AT-1979
- branch: `agent-task/at-1980-lld-new-lld-project-workflow-engine-python-v1-basi`
- allowed files: `02-lld-projects/workflow-engine/python/v1-basic/`; `02-lld-projects/workflow-engine/python/tests/`
- goal: Minimal correct implementation plus tests.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/workflow-engine/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project workflow-engine: Python v1-basic with tests`

### AT-1981: LLD: New LLD project workflow-engine: Python v2-extended

- id: AT-1981
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1977..AT-1980
- branch: `agent-task/at-1981-lld-new-lld-project-workflow-engine-python-v2-exte`
- allowed files: `02-lld-projects/workflow-engine/python/v2-extended/`; `02-lld-projects/workflow-engine/python/tests/`
- goal: Concurrency, limits and failure handling named in PITFALLS.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/workflow-engine/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project workflow-engine: Python v2-extended`

### AT-1982: LLD: New LLD project workflow-engine: Python v3-optimized

- id: AT-1982
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1977..AT-1981
- branch: `agent-task/at-1982-lld-new-lld-project-workflow-engine-python-v3-opti`
- allowed files: `02-lld-projects/workflow-engine/python/v3-optimized/`; `02-lld-projects/workflow-engine/python/tests/`
- goal: Optimized structure with a measured micro-benchmark in the test file.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/workflow-engine/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project workflow-engine: Python v3-optimized`

### AT-1983: LLD: New LLD project workflow-engine: Java v1-basic

- id: AT-1983
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-1977..AT-1982
- branch: `agent-task/at-1983-lld-new-lld-project-workflow-engine-java-v1-basic`
- allowed files: `02-lld-projects/workflow-engine/java/v1-basic/`; `02-lld-projects/workflow-engine/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project workflow-engine: Java v1-basic`

### AT-1984: LLD: New LLD project workflow-engine: Java v2-extended

- id: AT-1984
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1977..AT-1983
- branch: `agent-task/at-1984-lld-new-lld-project-workflow-engine-java-v2-extend`
- allowed files: `02-lld-projects/workflow-engine/java/v2-extended/`; `02-lld-projects/workflow-engine/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project workflow-engine: Java v2-extended`

### AT-1985: LLD: New LLD project workflow-engine: Java v3-optimized

- id: AT-1985
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1977..AT-1984
- branch: `agent-task/at-1985-lld-new-lld-project-workflow-engine-java-v3-optimi`
- allowed files: `02-lld-projects/workflow-engine/java/v3-optimized/`; `02-lld-projects/workflow-engine/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project workflow-engine: Java v3-optimized`

### AT-1986: LLD: New LLD project ticket-seat-hold-system: core docs

- id: AT-1986
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-1986-lld-new-lld-project-ticket-seat-hold-system-core-d`
- allowed files: `02-lld-projects/ticket-seat-hold-system/PROBLEM.md`; `02-lld-projects/ticket-seat-hold-system/APPROACH.md`; `02-lld-projects/ticket-seat-hold-system/DESIGN.md`
- goal: Create the folder with PROBLEM.md, APPROACH.md, DESIGN.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project ticket-seat-hold-system: core docs`

### AT-1987: LLD: New LLD project ticket-seat-hold-system: remaining docs

- id: AT-1987
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-1787, AT-1986
- branch: `agent-task/at-1987-lld-new-lld-project-ticket-seat-hold-system-remain`
- allowed files: `02-lld-projects/ticket-seat-hold-system/STRONG-ANSWER.md`; `02-lld-projects/ticket-seat-hold-system/PITFALLS.md`; `02-lld-projects/ticket-seat-hold-system/FOLLOW-UPS.md`; `02-lld-projects/ticket-seat-hold-system/RUBRIC.md`; `02-lld-projects/ticket-seat-hold-system/CODE-WALKTHROUGH.md`
- goal: Write STRONG-ANSWER.md, PITFALLS.md, FOLLOW-UPS.md, RUBRIC.md, CODE-WALKTHROUGH.md.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project ticket-seat-hold-system: remaining docs`

### AT-1988: LLD: New LLD project ticket-seat-hold-system: diagrams

- id: AT-1988
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, all AT-1986..AT-1987
- branch: `agent-task/at-1988-lld-new-lld-project-ticket-seat-hold-system-diagra`
- allowed files: `02-lld-projects/ticket-seat-hold-system/diagrams/*.mmd`; `02-lld-projects/ticket-seat-hold-system/DESIGN.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project ticket-seat-hold-system: diagrams`

### AT-1989: LLD: New LLD project ticket-seat-hold-system: Python v1-basic with tests

- id: AT-1989
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-1986..AT-1988
- branch: `agent-task/at-1989-lld-new-lld-project-ticket-seat-hold-system-python`
- allowed files: `02-lld-projects/ticket-seat-hold-system/python/v1-basic/`; `02-lld-projects/ticket-seat-hold-system/python/tests/`
- goal: Minimal correct implementation plus tests.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/ticket-seat-hold-system/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project ticket-seat-hold-system: Python v1-basic with tests`

### AT-1990: LLD: New LLD project ticket-seat-hold-system: Python v2-extended

- id: AT-1990
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1986..AT-1989
- branch: `agent-task/at-1990-lld-new-lld-project-ticket-seat-hold-system-python`
- allowed files: `02-lld-projects/ticket-seat-hold-system/python/v2-extended/`; `02-lld-projects/ticket-seat-hold-system/python/tests/`
- goal: Concurrency, limits and failure handling named in PITFALLS.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/ticket-seat-hold-system/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project ticket-seat-hold-system: Python v2-extended`

### AT-1991: LLD: New LLD project ticket-seat-hold-system: Python v3-optimized

- id: AT-1991
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1986..AT-1990
- branch: `agent-task/at-1991-lld-new-lld-project-ticket-seat-hold-system-python`
- allowed files: `02-lld-projects/ticket-seat-hold-system/python/v3-optimized/`; `02-lld-projects/ticket-seat-hold-system/python/tests/`
- goal: Optimized structure with a measured micro-benchmark in the test file.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/ticket-seat-hold-system/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project ticket-seat-hold-system: Python v3-optimized`

### AT-1992: LLD: New LLD project ticket-seat-hold-system: Java v1-basic

- id: AT-1992
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-1986..AT-1991
- branch: `agent-task/at-1992-lld-new-lld-project-ticket-seat-hold-system-java-v`
- allowed files: `02-lld-projects/ticket-seat-hold-system/java/v1-basic/`; `02-lld-projects/ticket-seat-hold-system/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project ticket-seat-hold-system: Java v1-basic`

### AT-1993: LLD: New LLD project ticket-seat-hold-system: Java v2-extended

- id: AT-1993
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1986..AT-1992
- branch: `agent-task/at-1993-lld-new-lld-project-ticket-seat-hold-system-java-v`
- allowed files: `02-lld-projects/ticket-seat-hold-system/java/v2-extended/`; `02-lld-projects/ticket-seat-hold-system/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project ticket-seat-hold-system: Java v2-extended`

### AT-1994: LLD: New LLD project ticket-seat-hold-system: Java v3-optimized

- id: AT-1994
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1986..AT-1993
- branch: `agent-task/at-1994-lld-new-lld-project-ticket-seat-hold-system-java-v`
- allowed files: `02-lld-projects/ticket-seat-hold-system/java/v3-optimized/`; `02-lld-projects/ticket-seat-hold-system/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project ticket-seat-hold-system: Java v3-optimized`

### AT-1995: LLD: New LLD project airline-reservation: core docs

- id: AT-1995
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-1995-lld-new-lld-project-airline-reservation-core-docs`
- allowed files: `02-lld-projects/airline-reservation/PROBLEM.md`; `02-lld-projects/airline-reservation/APPROACH.md`; `02-lld-projects/airline-reservation/DESIGN.md`
- goal: Create the folder with PROBLEM.md, APPROACH.md, DESIGN.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project airline-reservation: core docs`

### AT-1996: LLD: New LLD project airline-reservation: remaining docs

- id: AT-1996
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-1787, AT-1995
- branch: `agent-task/at-1996-lld-new-lld-project-airline-reservation-remaining`
- allowed files: `02-lld-projects/airline-reservation/STRONG-ANSWER.md`; `02-lld-projects/airline-reservation/PITFALLS.md`; `02-lld-projects/airline-reservation/FOLLOW-UPS.md`; `02-lld-projects/airline-reservation/RUBRIC.md`; `02-lld-projects/airline-reservation/CODE-WALKTHROUGH.md`
- goal: Write STRONG-ANSWER.md, PITFALLS.md, FOLLOW-UPS.md, RUBRIC.md, CODE-WALKTHROUGH.md.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project airline-reservation: remaining docs`

### AT-1997: LLD: New LLD project airline-reservation: diagrams

- id: AT-1997
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, all AT-1995..AT-1996
- branch: `agent-task/at-1997-lld-new-lld-project-airline-reservation-diagrams`
- allowed files: `02-lld-projects/airline-reservation/diagrams/*.mmd`; `02-lld-projects/airline-reservation/DESIGN.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project airline-reservation: diagrams`

### AT-1998: LLD: New LLD project airline-reservation: Python v1-basic with tests

- id: AT-1998
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-1995..AT-1997
- branch: `agent-task/at-1998-lld-new-lld-project-airline-reservation-python-v1`
- allowed files: `02-lld-projects/airline-reservation/python/v1-basic/`; `02-lld-projects/airline-reservation/python/tests/`
- goal: Minimal correct implementation plus tests.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/airline-reservation/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project airline-reservation: Python v1-basic with tests`

### AT-1999: LLD: New LLD project airline-reservation: Python v2-extended

- id: AT-1999
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1995..AT-1998
- branch: `agent-task/at-1999-lld-new-lld-project-airline-reservation-python-v2`
- allowed files: `02-lld-projects/airline-reservation/python/v2-extended/`; `02-lld-projects/airline-reservation/python/tests/`
- goal: Concurrency, limits and failure handling named in PITFALLS.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/airline-reservation/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project airline-reservation: Python v2-extended`

### AT-2000: LLD: New LLD project airline-reservation: Python v3-optimized

- id: AT-2000
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1995..AT-1999
- branch: `agent-task/at-2000-lld-new-lld-project-airline-reservation-python-v3`
- allowed files: `02-lld-projects/airline-reservation/python/v3-optimized/`; `02-lld-projects/airline-reservation/python/tests/`
- goal: Optimized structure with a measured micro-benchmark in the test file.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/airline-reservation/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project airline-reservation: Python v3-optimized`

### AT-2001: LLD: New LLD project airline-reservation: Java v1-basic

- id: AT-2001
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-1995..AT-2000
- branch: `agent-task/at-2001-lld-new-lld-project-airline-reservation-java-v1-ba`
- allowed files: `02-lld-projects/airline-reservation/java/v1-basic/`; `02-lld-projects/airline-reservation/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project airline-reservation: Java v1-basic`

### AT-2002: LLD: New LLD project airline-reservation: Java v2-extended

- id: AT-2002
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1995..AT-2001
- branch: `agent-task/at-2002-lld-new-lld-project-airline-reservation-java-v2-ex`
- allowed files: `02-lld-projects/airline-reservation/java/v2-extended/`; `02-lld-projects/airline-reservation/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project airline-reservation: Java v2-extended`

### AT-2003: LLD: New LLD project airline-reservation: Java v3-optimized

- id: AT-2003
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-1995..AT-2002
- branch: `agent-task/at-2003-lld-new-lld-project-airline-reservation-java-v3-op`
- allowed files: `02-lld-projects/airline-reservation/java/v3-optimized/`; `02-lld-projects/airline-reservation/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project airline-reservation: Java v3-optimized`

### AT-2004: LLD: New LLD project tournament-bracket: core docs

- id: AT-2004
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2004-lld-new-lld-project-tournament-bracket-core-docs`
- allowed files: `02-lld-projects/tournament-bracket/PROBLEM.md`; `02-lld-projects/tournament-bracket/APPROACH.md`; `02-lld-projects/tournament-bracket/DESIGN.md`
- goal: Create the folder with PROBLEM.md, APPROACH.md, DESIGN.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project tournament-bracket: core docs`

### AT-2005: LLD: New LLD project tournament-bracket: remaining docs

- id: AT-2005
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-1787, AT-2004
- branch: `agent-task/at-2005-lld-new-lld-project-tournament-bracket-remaining-d`
- allowed files: `02-lld-projects/tournament-bracket/STRONG-ANSWER.md`; `02-lld-projects/tournament-bracket/PITFALLS.md`; `02-lld-projects/tournament-bracket/FOLLOW-UPS.md`; `02-lld-projects/tournament-bracket/RUBRIC.md`; `02-lld-projects/tournament-bracket/CODE-WALKTHROUGH.md`
- goal: Write STRONG-ANSWER.md, PITFALLS.md, FOLLOW-UPS.md, RUBRIC.md, CODE-WALKTHROUGH.md.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project tournament-bracket: remaining docs`

### AT-2006: LLD: New LLD project tournament-bracket: diagrams

- id: AT-2006
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, all AT-2004..AT-2005
- branch: `agent-task/at-2006-lld-new-lld-project-tournament-bracket-diagrams`
- allowed files: `02-lld-projects/tournament-bracket/diagrams/*.mmd`; `02-lld-projects/tournament-bracket/DESIGN.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project tournament-bracket: diagrams`

### AT-2007: LLD: New LLD project tournament-bracket: Python v1-basic with tests

- id: AT-2007
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-2004..AT-2006
- branch: `agent-task/at-2007-lld-new-lld-project-tournament-bracket-python-v1-b`
- allowed files: `02-lld-projects/tournament-bracket/python/v1-basic/`; `02-lld-projects/tournament-bracket/python/tests/`
- goal: Minimal correct implementation plus tests.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/tournament-bracket/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project tournament-bracket: Python v1-basic with tests`

### AT-2008: LLD: New LLD project tournament-bracket: Python v2-extended

- id: AT-2008
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-2004..AT-2007
- branch: `agent-task/at-2008-lld-new-lld-project-tournament-bracket-python-v2-e`
- allowed files: `02-lld-projects/tournament-bracket/python/v2-extended/`; `02-lld-projects/tournament-bracket/python/tests/`
- goal: Concurrency, limits and failure handling named in PITFALLS.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/tournament-bracket/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project tournament-bracket: Python v2-extended`

### AT-2009: LLD: New LLD project tournament-bracket: Python v3-optimized

- id: AT-2009
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-2004..AT-2008
- branch: `agent-task/at-2009-lld-new-lld-project-tournament-bracket-python-v3-o`
- allowed files: `02-lld-projects/tournament-bracket/python/v3-optimized/`; `02-lld-projects/tournament-bracket/python/tests/`
- goal: Optimized structure with a measured micro-benchmark in the test file.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/tournament-bracket/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project tournament-bracket: Python v3-optimized`

### AT-2010: LLD: New LLD project tournament-bracket: Java v1-basic

- id: AT-2010
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-2004..AT-2009
- branch: `agent-task/at-2010-lld-new-lld-project-tournament-bracket-java-v1-bas`
- allowed files: `02-lld-projects/tournament-bracket/java/v1-basic/`; `02-lld-projects/tournament-bracket/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project tournament-bracket: Java v1-basic`

### AT-2011: LLD: New LLD project tournament-bracket: Java v2-extended

- id: AT-2011
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-2004..AT-2010
- branch: `agent-task/at-2011-lld-new-lld-project-tournament-bracket-java-v2-ext`
- allowed files: `02-lld-projects/tournament-bracket/java/v2-extended/`; `02-lld-projects/tournament-bracket/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project tournament-bracket: Java v2-extended`

### AT-2012: LLD: New LLD project tournament-bracket: Java v3-optimized

- id: AT-2012
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-2004..AT-2011
- branch: `agent-task/at-2012-lld-new-lld-project-tournament-bracket-java-v3-opt`
- allowed files: `02-lld-projects/tournament-bracket/java/v3-optimized/`; `02-lld-projects/tournament-bracket/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project tournament-bracket: Java v3-optimized`

### AT-2013: LLD: New LLD project chat-room-server: core docs

- id: AT-2013
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2013-lld-new-lld-project-chat-room-server-core-docs`
- allowed files: `02-lld-projects/chat-room-server/PROBLEM.md`; `02-lld-projects/chat-room-server/APPROACH.md`; `02-lld-projects/chat-room-server/DESIGN.md`
- goal: Create the folder with PROBLEM.md, APPROACH.md, DESIGN.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project chat-room-server: core docs`

### AT-2014: LLD: New LLD project chat-room-server: remaining docs

- id: AT-2014
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-1787, AT-2013
- branch: `agent-task/at-2014-lld-new-lld-project-chat-room-server-remaining-doc`
- allowed files: `02-lld-projects/chat-room-server/STRONG-ANSWER.md`; `02-lld-projects/chat-room-server/PITFALLS.md`; `02-lld-projects/chat-room-server/FOLLOW-UPS.md`; `02-lld-projects/chat-room-server/RUBRIC.md`; `02-lld-projects/chat-room-server/CODE-WALKTHROUGH.md`
- goal: Write STRONG-ANSWER.md, PITFALLS.md, FOLLOW-UPS.md, RUBRIC.md, CODE-WALKTHROUGH.md.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project chat-room-server: remaining docs`

### AT-2015: LLD: New LLD project chat-room-server: diagrams

- id: AT-2015
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, all AT-2013..AT-2014
- branch: `agent-task/at-2015-lld-new-lld-project-chat-room-server-diagrams`
- allowed files: `02-lld-projects/chat-room-server/diagrams/*.mmd`; `02-lld-projects/chat-room-server/DESIGN.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project chat-room-server: diagrams`

### AT-2016: LLD: New LLD project chat-room-server: Python v1-basic with tests

- id: AT-2016
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-2013..AT-2015
- branch: `agent-task/at-2016-lld-new-lld-project-chat-room-server-python-v1-bas`
- allowed files: `02-lld-projects/chat-room-server/python/v1-basic/`; `02-lld-projects/chat-room-server/python/tests/`
- goal: Minimal correct implementation plus tests.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/chat-room-server/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project chat-room-server: Python v1-basic with tests`

### AT-2017: LLD: New LLD project chat-room-server: Python v2-extended

- id: AT-2017
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-2013..AT-2016
- branch: `agent-task/at-2017-lld-new-lld-project-chat-room-server-python-v2-ext`
- allowed files: `02-lld-projects/chat-room-server/python/v2-extended/`; `02-lld-projects/chat-room-server/python/tests/`
- goal: Concurrency, limits and failure handling named in PITFALLS.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/chat-room-server/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project chat-room-server: Python v2-extended`

### AT-2018: LLD: New LLD project chat-room-server: Python v3-optimized

- id: AT-2018
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-2013..AT-2017
- branch: `agent-task/at-2018-lld-new-lld-project-chat-room-server-python-v3-opt`
- allowed files: `02-lld-projects/chat-room-server/python/v3-optimized/`; `02-lld-projects/chat-room-server/python/tests/`
- goal: Optimized structure with a measured micro-benchmark in the test file.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/chat-room-server/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project chat-room-server: Python v3-optimized`

### AT-2019: LLD: New LLD project chat-room-server: Java v1-basic

- id: AT-2019
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-2013..AT-2018
- branch: `agent-task/at-2019-lld-new-lld-project-chat-room-server-java-v1-basic`
- allowed files: `02-lld-projects/chat-room-server/java/v1-basic/`; `02-lld-projects/chat-room-server/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project chat-room-server: Java v1-basic`

### AT-2020: LLD: New LLD project chat-room-server: Java v2-extended

- id: AT-2020
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-2013..AT-2019
- branch: `agent-task/at-2020-lld-new-lld-project-chat-room-server-java-v2-exten`
- allowed files: `02-lld-projects/chat-room-server/java/v2-extended/`; `02-lld-projects/chat-room-server/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project chat-room-server: Java v2-extended`

### AT-2021: LLD: New LLD project chat-room-server: Java v3-optimized

- id: AT-2021
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-2013..AT-2020
- branch: `agent-task/at-2021-lld-new-lld-project-chat-room-server-java-v3-optim`
- allowed files: `02-lld-projects/chat-room-server/java/v3-optimized/`; `02-lld-projects/chat-room-server/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project chat-room-server: Java v3-optimized`

### AT-2022: LLD: New LLD project shopping-recommendation-rules: core docs

- id: AT-2022
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2022-lld-new-lld-project-shopping-recommendation-rules`
- allowed files: `02-lld-projects/shopping-recommendation-rules/PROBLEM.md`; `02-lld-projects/shopping-recommendation-rules/APPROACH.md`; `02-lld-projects/shopping-recommendation-rules/DESIGN.md`
- goal: Create the folder with PROBLEM.md, APPROACH.md, DESIGN.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project shopping-recommendation-rules: core docs`

### AT-2023: LLD: New LLD project shopping-recommendation-rules: remaining docs

- id: AT-2023
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-1787, AT-2022
- branch: `agent-task/at-2023-lld-new-lld-project-shopping-recommendation-rules`
- allowed files: `02-lld-projects/shopping-recommendation-rules/STRONG-ANSWER.md`; `02-lld-projects/shopping-recommendation-rules/PITFALLS.md`; `02-lld-projects/shopping-recommendation-rules/FOLLOW-UPS.md`; `02-lld-projects/shopping-recommendation-rules/RUBRIC.md`; `02-lld-projects/shopping-recommendation-rules/CODE-WALKTHROUGH.md`
- goal: Write STRONG-ANSWER.md, PITFALLS.md, FOLLOW-UPS.md, RUBRIC.md, CODE-WALKTHROUGH.md.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project shopping-recommendation-rules: remaining docs`

### AT-2024: LLD: New LLD project shopping-recommendation-rules: diagrams

- id: AT-2024
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, all AT-2022..AT-2023
- branch: `agent-task/at-2024-lld-new-lld-project-shopping-recommendation-rules`
- allowed files: `02-lld-projects/shopping-recommendation-rules/diagrams/*.mmd`; `02-lld-projects/shopping-recommendation-rules/DESIGN.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project shopping-recommendation-rules: diagrams`

### AT-2025: LLD: New LLD project shopping-recommendation-rules: Python v1-basic with tests

- id: AT-2025
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-2022..AT-2024
- branch: `agent-task/at-2025-lld-new-lld-project-shopping-recommendation-rules`
- allowed files: `02-lld-projects/shopping-recommendation-rules/python/v1-basic/`; `02-lld-projects/shopping-recommendation-rules/python/tests/`
- goal: Minimal correct implementation plus tests.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/shopping-recommendation-rules/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project shopping-recommendation-rules: Python v1-basic with te`

### AT-2026: LLD: New LLD project shopping-recommendation-rules: Python v2-extended

- id: AT-2026
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-2022..AT-2025
- branch: `agent-task/at-2026-lld-new-lld-project-shopping-recommendation-rules`
- allowed files: `02-lld-projects/shopping-recommendation-rules/python/v2-extended/`; `02-lld-projects/shopping-recommendation-rules/python/tests/`
- goal: Concurrency, limits and failure handling named in PITFALLS.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/shopping-recommendation-rules/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project shopping-recommendation-rules: Python v2-extended`

### AT-2027: LLD: New LLD project shopping-recommendation-rules: Python v3-optimized

- id: AT-2027
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-2022..AT-2026
- branch: `agent-task/at-2027-lld-new-lld-project-shopping-recommendation-rules`
- allowed files: `02-lld-projects/shopping-recommendation-rules/python/v3-optimized/`; `02-lld-projects/shopping-recommendation-rules/python/tests/`
- goal: Optimized structure with a measured micro-benchmark in the test file.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/shopping-recommendation-rules/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project shopping-recommendation-rules: Python v3-optimized`

### AT-2028: LLD: New LLD project shopping-recommendation-rules: Java v1-basic

- id: AT-2028
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-2022..AT-2027
- branch: `agent-task/at-2028-lld-new-lld-project-shopping-recommendation-rules`
- allowed files: `02-lld-projects/shopping-recommendation-rules/java/v1-basic/`; `02-lld-projects/shopping-recommendation-rules/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project shopping-recommendation-rules: Java v1-basic`

### AT-2029: LLD: New LLD project shopping-recommendation-rules: Java v2-extended

- id: AT-2029
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-2022..AT-2028
- branch: `agent-task/at-2029-lld-new-lld-project-shopping-recommendation-rules`
- allowed files: `02-lld-projects/shopping-recommendation-rules/java/v2-extended/`; `02-lld-projects/shopping-recommendation-rules/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project shopping-recommendation-rules: Java v2-extended`

### AT-2030: LLD: New LLD project shopping-recommendation-rules: Java v3-optimized

- id: AT-2030
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-2022..AT-2029
- branch: `agent-task/at-2030-lld-new-lld-project-shopping-recommendation-rules`
- allowed files: `02-lld-projects/shopping-recommendation-rules/java/v3-optimized/`; `02-lld-projects/shopping-recommendation-rules/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project shopping-recommendation-rules: Java v3-optimized`

### AT-2031: LLD: New LLD project metrics-collector-sdk: core docs

- id: AT-2031
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2031-lld-new-lld-project-metrics-collector-sdk-core-doc`
- allowed files: `02-lld-projects/metrics-collector-sdk/PROBLEM.md`; `02-lld-projects/metrics-collector-sdk/APPROACH.md`; `02-lld-projects/metrics-collector-sdk/DESIGN.md`
- goal: Create the folder with PROBLEM.md, APPROACH.md, DESIGN.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project metrics-collector-sdk: core docs`

### AT-2032: LLD: New LLD project metrics-collector-sdk: remaining docs

- id: AT-2032
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-1787, AT-2031
- branch: `agent-task/at-2032-lld-new-lld-project-metrics-collector-sdk-remainin`
- allowed files: `02-lld-projects/metrics-collector-sdk/STRONG-ANSWER.md`; `02-lld-projects/metrics-collector-sdk/PITFALLS.md`; `02-lld-projects/metrics-collector-sdk/FOLLOW-UPS.md`; `02-lld-projects/metrics-collector-sdk/RUBRIC.md`; `02-lld-projects/metrics-collector-sdk/CODE-WALKTHROUGH.md`
- goal: Write STRONG-ANSWER.md, PITFALLS.md, FOLLOW-UPS.md, RUBRIC.md, CODE-WALKTHROUGH.md.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project metrics-collector-sdk: remaining docs`

### AT-2033: LLD: New LLD project metrics-collector-sdk: diagrams

- id: AT-2033
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, all AT-2031..AT-2032
- branch: `agent-task/at-2033-lld-new-lld-project-metrics-collector-sdk-diagrams`
- allowed files: `02-lld-projects/metrics-collector-sdk/diagrams/*.mmd`; `02-lld-projects/metrics-collector-sdk/DESIGN.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project metrics-collector-sdk: diagrams`

### AT-2034: LLD: New LLD project metrics-collector-sdk: Python v1-basic with tests

- id: AT-2034
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-2031..AT-2033
- branch: `agent-task/at-2034-lld-new-lld-project-metrics-collector-sdk-python-v`
- allowed files: `02-lld-projects/metrics-collector-sdk/python/v1-basic/`; `02-lld-projects/metrics-collector-sdk/python/tests/`
- goal: Minimal correct implementation plus tests.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/metrics-collector-sdk/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project metrics-collector-sdk: Python v1-basic with tests`

### AT-2035: LLD: New LLD project metrics-collector-sdk: Python v2-extended

- id: AT-2035
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-2031..AT-2034
- branch: `agent-task/at-2035-lld-new-lld-project-metrics-collector-sdk-python-v`
- allowed files: `02-lld-projects/metrics-collector-sdk/python/v2-extended/`; `02-lld-projects/metrics-collector-sdk/python/tests/`
- goal: Concurrency, limits and failure handling named in PITFALLS.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/metrics-collector-sdk/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project metrics-collector-sdk: Python v2-extended`

### AT-2036: LLD: New LLD project metrics-collector-sdk: Python v3-optimized

- id: AT-2036
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-2031..AT-2035
- branch: `agent-task/at-2036-lld-new-lld-project-metrics-collector-sdk-python-v`
- allowed files: `02-lld-projects/metrics-collector-sdk/python/v3-optimized/`; `02-lld-projects/metrics-collector-sdk/python/tests/`
- goal: Optimized structure with a measured micro-benchmark in the test file.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/metrics-collector-sdk/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project metrics-collector-sdk: Python v3-optimized`

### AT-2037: LLD: New LLD project metrics-collector-sdk: Java v1-basic

- id: AT-2037
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-2031..AT-2036
- branch: `agent-task/at-2037-lld-new-lld-project-metrics-collector-sdk-java-v1`
- allowed files: `02-lld-projects/metrics-collector-sdk/java/v1-basic/`; `02-lld-projects/metrics-collector-sdk/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project metrics-collector-sdk: Java v1-basic`

### AT-2038: LLD: New LLD project metrics-collector-sdk: Java v2-extended

- id: AT-2038
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-2031..AT-2037
- branch: `agent-task/at-2038-lld-new-lld-project-metrics-collector-sdk-java-v2`
- allowed files: `02-lld-projects/metrics-collector-sdk/java/v2-extended/`; `02-lld-projects/metrics-collector-sdk/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project metrics-collector-sdk: Java v2-extended`

### AT-2039: LLD: New LLD project metrics-collector-sdk: Java v3-optimized

- id: AT-2039
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-2031..AT-2038
- branch: `agent-task/at-2039-lld-new-lld-project-metrics-collector-sdk-java-v3`
- allowed files: `02-lld-projects/metrics-collector-sdk/java/v3-optimized/`; `02-lld-projects/metrics-collector-sdk/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project metrics-collector-sdk: Java v3-optimized`

### AT-2040: LLD: New LLD project dependency-injection-container: core docs

- id: AT-2040
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2040-lld-new-lld-project-dependency-injection-container`
- allowed files: `02-lld-projects/dependency-injection-container/PROBLEM.md`; `02-lld-projects/dependency-injection-container/APPROACH.md`; `02-lld-projects/dependency-injection-container/DESIGN.md`
- goal: Create the folder with PROBLEM.md, APPROACH.md, DESIGN.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project dependency-injection-container: core docs`

### AT-2041: LLD: New LLD project dependency-injection-container: remaining docs

- id: AT-2041
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-1787, AT-2040
- branch: `agent-task/at-2041-lld-new-lld-project-dependency-injection-container`
- allowed files: `02-lld-projects/dependency-injection-container/STRONG-ANSWER.md`; `02-lld-projects/dependency-injection-container/PITFALLS.md`; `02-lld-projects/dependency-injection-container/FOLLOW-UPS.md`; `02-lld-projects/dependency-injection-container/RUBRIC.md`; `02-lld-projects/dependency-injection-container/CODE-WALKTHROUGH.md`
- goal: Write STRONG-ANSWER.md, PITFALLS.md, FOLLOW-UPS.md, RUBRIC.md, CODE-WALKTHROUGH.md.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project dependency-injection-container: remaining docs`

### AT-2042: LLD: New LLD project dependency-injection-container: diagrams

- id: AT-2042
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, all AT-2040..AT-2041
- branch: `agent-task/at-2042-lld-new-lld-project-dependency-injection-container`
- allowed files: `02-lld-projects/dependency-injection-container/diagrams/*.mmd`; `02-lld-projects/dependency-injection-container/DESIGN.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New LLD project dependency-injection-container: diagrams`

### AT-2043: LLD: New LLD project dependency-injection-container: Python v1-basic with tests

- id: AT-2043
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-2040..AT-2042
- branch: `agent-task/at-2043-lld-new-lld-project-dependency-injection-container`
- allowed files: `02-lld-projects/dependency-injection-container/python/v1-basic/`; `02-lld-projects/dependency-injection-container/python/tests/`
- goal: Minimal correct implementation plus tests.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/dependency-injection-container/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project dependency-injection-container: Python v1-basic with t`

### AT-2044: LLD: New LLD project dependency-injection-container: Python v2-extended

- id: AT-2044
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-2040..AT-2043
- branch: `agent-task/at-2044-lld-new-lld-project-dependency-injection-container`
- allowed files: `02-lld-projects/dependency-injection-container/python/v2-extended/`; `02-lld-projects/dependency-injection-container/python/tests/`
- goal: Concurrency, limits and failure handling named in PITFALLS.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/dependency-injection-container/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project dependency-injection-container: Python v2-extended`

### AT-2045: LLD: New LLD project dependency-injection-container: Python v3-optimized

- id: AT-2045
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-2040..AT-2044
- branch: `agent-task/at-2045-lld-new-lld-project-dependency-injection-container`
- allowed files: `02-lld-projects/dependency-injection-container/python/v3-optimized/`; `02-lld-projects/dependency-injection-container/python/tests/`
- goal: Optimized structure with a measured micro-benchmark in the test file.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/dependency-injection-container/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project dependency-injection-container: Python v3-optimized`

### AT-2046: LLD: New LLD project dependency-injection-container: Java v1-basic

- id: AT-2046
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-2040..AT-2045
- branch: `agent-task/at-2046-lld-new-lld-project-dependency-injection-container`
- allowed files: `02-lld-projects/dependency-injection-container/java/v1-basic/`; `02-lld-projects/dependency-injection-container/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project dependency-injection-container: Java v1-basic`

### AT-2047: LLD: New LLD project dependency-injection-container: Java v2-extended

- id: AT-2047
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-2040..AT-2046
- branch: `agent-task/at-2047-lld-new-lld-project-dependency-injection-container`
- allowed files: `02-lld-projects/dependency-injection-container/java/v2-extended/`; `02-lld-projects/dependency-injection-container/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project dependency-injection-container: Java v2-extended`

### AT-2048: LLD: New LLD project dependency-injection-container: Java v3-optimized

- id: AT-2048
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-2040..AT-2047
- branch: `agent-task/at-2048-lld-new-lld-project-dependency-injection-container`
- allowed files: `02-lld-projects/dependency-injection-container/java/v3-optimized/`; `02-lld-projects/dependency-injection-container/java/tests/`
- goal: Mirror the Python track in Java 11 with tests.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New LLD project dependency-injection-container: Java v3-optimized`
