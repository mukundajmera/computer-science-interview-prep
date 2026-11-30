# W9: Hotspot sync (sync)

8 tasks, first ID AT-467, last ID AT-2851 (checkpoints may be interleaved). Global rules and the PR template are in [../README.md](../README.md). Each task is one branch, one commit and one PR; touch only the listed files.

### AT-467: Sync hotspot files after W1 (heading alignment)

- id: AT-467
- status: PLANNED
- type: sync | wave: W9 | size: M
- depends_on: all AT-276..AT-466
- branch: `agent-task/at-467-sync-hotspot-files-after-w1-heading-alignment`
- allowed files: `resources/CONTENT-UI-MAP.md, README.md, CONCEPTS.md, 01-design-patterns/COMPLETION-MATRIX.md, 02-lld-projects/lld-doc-coverage-matrix.md, 03-hld-concepts/README.md, resources/ASSESSMENT-COVERAGE-MATRIX.md, resources/HLD-PROJECT-READINESS-MATRIX.md, resources/executable-sample-inventory.md, flashcards/README.md, quizzes/README.md, solutions/README.md, resources/flashcard-answer-keys/README.md, case-studies/README.md, apps/portal/src/content/registry.ts`
- goal: Refresh counts, inventory files, registry and UI map to match what waves up to W1 landed. Only this task may edit hotspot files. Depends on every W1 task.
- checks: python3 scripts/check_content_inventory.py; python3 scripts/check_learning_metadata.py; python3 scripts/check_markdown_links.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `chore: Sync hotspot files after W1 (heading alignment)`

### AT-632: Sync hotspot files after W2 (missing artifacts and diagrams)

- id: AT-632
- status: PLANNED
- type: sync | wave: W9 | size: M
- depends_on: all AT-467..AT-631
- branch: `agent-task/at-632-sync-hotspot-files-after-w2-missing-artifacts-and`
- allowed files: `resources/CONTENT-UI-MAP.md, README.md, CONCEPTS.md, 01-design-patterns/COMPLETION-MATRIX.md, 02-lld-projects/lld-doc-coverage-matrix.md, 03-hld-concepts/README.md, resources/ASSESSMENT-COVERAGE-MATRIX.md, resources/HLD-PROJECT-READINESS-MATRIX.md, resources/executable-sample-inventory.md, flashcards/README.md, quizzes/README.md, solutions/README.md, resources/flashcard-answer-keys/README.md, case-studies/README.md, apps/portal/src/content/registry.ts`
- goal: Refresh counts, inventory files, registry and UI map to match what waves up to W2 landed. Only this task may edit hotspot files. Depends on every W2 task.
- checks: python3 scripts/check_content_inventory.py; python3 scripts/check_learning_metadata.py; python3 scripts/check_markdown_links.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `chore: Sync hotspot files after W2 (missing artifacts and diagrams)`

### AT-1245: Sync hotspot files after W3 (depth content)

- id: AT-1245
- status: PLANNED
- type: sync | wave: W9 | size: M
- depends_on: AT-467, all AT-632..AT-1244
- branch: `agent-task/at-1245-sync-hotspot-files-after-w3-depth-content`
- allowed files: `resources/CONTENT-UI-MAP.md, README.md, CONCEPTS.md, 01-design-patterns/COMPLETION-MATRIX.md, 02-lld-projects/lld-doc-coverage-matrix.md, 03-hld-concepts/README.md, resources/ASSESSMENT-COVERAGE-MATRIX.md, resources/HLD-PROJECT-READINESS-MATRIX.md, resources/executable-sample-inventory.md, flashcards/README.md, quizzes/README.md, solutions/README.md, resources/flashcard-answer-keys/README.md, case-studies/README.md, apps/portal/src/content/registry.ts`
- goal: Refresh counts, inventory files, registry and UI map to match what waves up to W3 landed. Only this task may edit hotspot files. Depends on every W3 task.
- checks: python3 scripts/check_content_inventory.py; python3 scripts/check_learning_metadata.py; python3 scripts/check_markdown_links.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `chore: Sync hotspot files after W3 (depth content)`

### AT-1705: Sync hotspot files after W4 (code tracks and tests)

- id: AT-1705
- status: PLANNED
- type: sync | wave: W9 | size: M
- depends_on: AT-467, AT-632, all AT-1245..AT-1704
- branch: `agent-task/at-1705-sync-hotspot-files-after-w4-code-tracks-and-tests`
- allowed files: `resources/CONTENT-UI-MAP.md, README.md, CONCEPTS.md, 01-design-patterns/COMPLETION-MATRIX.md, 02-lld-projects/lld-doc-coverage-matrix.md, 03-hld-concepts/README.md, resources/ASSESSMENT-COVERAGE-MATRIX.md, resources/HLD-PROJECT-READINESS-MATRIX.md, resources/executable-sample-inventory.md, flashcards/README.md, quizzes/README.md, solutions/README.md, resources/flashcard-answer-keys/README.md, case-studies/README.md, apps/portal/src/content/registry.ts`
- goal: Refresh counts, inventory files, registry and UI map to match what waves up to W4 landed. Only this task may edit hotspot files. Depends on every W4 task.
- checks: python3 scripts/check_content_inventory.py; python3 scripts/check_learning_metadata.py; python3 scripts/check_markdown_links.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `chore: Sync hotspot files after W4 (code tracks and tests)`

### AT-1787: Sync hotspot files after W5 (practice assets)

- id: AT-1787
- status: PLANNED
- type: sync | wave: W9 | size: M
- depends_on: AT-467, AT-632, AT-1245, all AT-1705..AT-1786
- branch: `agent-task/at-1787-sync-hotspot-files-after-w5-practice-assets`
- allowed files: `resources/CONTENT-UI-MAP.md, README.md, CONCEPTS.md, 01-design-patterns/COMPLETION-MATRIX.md, 02-lld-projects/lld-doc-coverage-matrix.md, 03-hld-concepts/README.md, resources/ASSESSMENT-COVERAGE-MATRIX.md, resources/HLD-PROJECT-READINESS-MATRIX.md, resources/executable-sample-inventory.md, flashcards/README.md, quizzes/README.md, solutions/README.md, resources/flashcard-answer-keys/README.md, case-studies/README.md, apps/portal/src/content/registry.ts`
- goal: Refresh counts, inventory files, registry and UI map to match what waves up to W5 landed. Only this task may edit hotspot files. Depends on every W5 task.
- checks: python3 scripts/check_content_inventory.py; python3 scripts/check_learning_metadata.py; python3 scripts/check_markdown_links.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `chore: Sync hotspot files after W5 (practice assets)`

### AT-2545: Sync hotspot files after W6 (new topic areas)

- id: AT-2545
- status: PLANNED
- type: sync | wave: W9 | size: M
- depends_on: AT-467, AT-632, AT-1245, AT-1705, all AT-1787..AT-2544
- branch: `agent-task/at-2545-sync-hotspot-files-after-w6-new-topic-areas`
- allowed files: `resources/CONTENT-UI-MAP.md, README.md, CONCEPTS.md, 01-design-patterns/COMPLETION-MATRIX.md, 02-lld-projects/lld-doc-coverage-matrix.md, 03-hld-concepts/README.md, resources/ASSESSMENT-COVERAGE-MATRIX.md, resources/HLD-PROJECT-READINESS-MATRIX.md, resources/executable-sample-inventory.md, flashcards/README.md, quizzes/README.md, solutions/README.md, resources/flashcard-answer-keys/README.md, case-studies/README.md, apps/portal/src/content/registry.ts`
- goal: Refresh counts, inventory files, registry and UI map to match what waves up to W6 landed. Only this task may edit hotspot files. Depends on every W6 task.
- checks: python3 scripts/check_content_inventory.py; python3 scripts/check_learning_metadata.py; python3 scripts/check_markdown_links.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `chore: Sync hotspot files after W6 (new topic areas)`

### AT-2824: Sync hotspot files after W7 (case studies and resources)

- id: AT-2824
- status: PLANNED
- type: sync | wave: W9 | size: M
- depends_on: AT-467, AT-632, AT-1245, AT-1705, AT-1787, all AT-2545..AT-2823
- branch: `agent-task/at-2824-sync-hotspot-files-after-w7-case-studies-and-resou`
- allowed files: `resources/CONTENT-UI-MAP.md, README.md, CONCEPTS.md, 01-design-patterns/COMPLETION-MATRIX.md, 02-lld-projects/lld-doc-coverage-matrix.md, 03-hld-concepts/README.md, resources/ASSESSMENT-COVERAGE-MATRIX.md, resources/HLD-PROJECT-READINESS-MATRIX.md, resources/executable-sample-inventory.md, flashcards/README.md, quizzes/README.md, solutions/README.md, resources/flashcard-answer-keys/README.md, case-studies/README.md, apps/portal/src/content/registry.ts`
- goal: Refresh counts, inventory files, registry and UI map to match what waves up to W7 landed. Only this task may edit hotspot files. Depends on every W7 task.
- checks: python3 scripts/check_content_inventory.py; python3 scripts/check_learning_metadata.py; python3 scripts/check_markdown_links.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `chore: Sync hotspot files after W7 (case studies and resources)`

### AT-2851: Sync hotspot files after W8 (portal)

- id: AT-2851
- status: PLANNED
- type: sync | wave: W9 | size: M
- depends_on: AT-467, AT-632, AT-1245, AT-1705, AT-1787, all AT-2545..AT-2546, all AT-2824..AT-2850
- branch: `agent-task/at-2851-sync-hotspot-files-after-w8-portal`
- allowed files: `resources/CONTENT-UI-MAP.md, README.md, CONCEPTS.md, 01-design-patterns/COMPLETION-MATRIX.md, 02-lld-projects/lld-doc-coverage-matrix.md, 03-hld-concepts/README.md, resources/ASSESSMENT-COVERAGE-MATRIX.md, resources/HLD-PROJECT-READINESS-MATRIX.md, resources/executable-sample-inventory.md, flashcards/README.md, quizzes/README.md, solutions/README.md, resources/flashcard-answer-keys/README.md, case-studies/README.md, apps/portal/src/content/registry.ts`
- goal: Refresh counts, inventory files, registry and UI map to match what waves up to W8 landed. Only this task may edit hotspot files. Depends on every W8 task.
- checks: python3 scripts/check_content_inventory.py; python3 scripts/check_learning_metadata.py; python3 scripts/check_markdown_links.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `chore: Sync hotspot files after W8 (portal)`
