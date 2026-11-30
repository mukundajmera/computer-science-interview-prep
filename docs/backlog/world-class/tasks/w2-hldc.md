# W2: Missing artifacts and diagrams (hldc)

25 tasks, first ID AT-576, last ID AT-600 (checkpoints may be interleaved). Global rules and the PR template are in [../README.md](../README.md). Each task is one branch, one commit and one PR; touch only the listed files.

### AT-576: HLDC: Add architecture or class diagram for cap-theorem

- id: AT-576
- status: PLANNED
- type: diagram | wave: W2 | size: S
- depends_on: AT-383, AT-467
- branch: `agent-task/at-576-hldc-add-architecture-or-class-diagram-for-cap-the`
- allowed files: `03-hld-concepts/cap-theorem/diagrams/*.mmd`; `03-hld-concepts/cap-theorem/THEORY.md`
- goal: Unit has no Mermaid diagram. Add one .mmd source (component or class view) and embed or link it where the design is described.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add architecture or class diagram for cap-theorem`

### AT-577: HLDC: Add architecture or class diagram for consistent-hashing

- id: AT-577
- status: PLANNED
- type: diagram | wave: W2 | size: S
- depends_on: AT-385, AT-467
- branch: `agent-task/at-577-hldc-add-architecture-or-class-diagram-for-consist`
- allowed files: `03-hld-concepts/consistent-hashing/diagrams/*.mmd`; `03-hld-concepts/consistent-hashing/THEORY.md`
- goal: Unit has no Mermaid diagram. Add one .mmd source (component or class view) and embed or link it where the design is described.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add architecture or class diagram for consistent-hashing`

### AT-578: HLDC: Add architecture or class diagram for contention-control

- id: AT-578
- status: PLANNED
- type: diagram | wave: W2 | size: S
- depends_on: AT-386, AT-467
- branch: `agent-task/at-578-hldc-add-architecture-or-class-diagram-for-content`
- allowed files: `03-hld-concepts/contention-control/diagrams/*.mmd`; `03-hld-concepts/contention-control/THEORY.md`
- goal: Unit has no Mermaid diagram. Add one .mmd source (component or class view) and embed or link it where the design is described.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add architecture or class diagram for contention-control`

### AT-579: HLDC: Add architecture or class diagram for database-sharding

- id: AT-579
- status: PLANNED
- type: diagram | wave: W2 | size: S
- depends_on: AT-390, AT-467
- branch: `agent-task/at-579-hldc-add-architecture-or-class-diagram-for-databas`
- allowed files: `03-hld-concepts/database-sharding/diagrams/*.mmd`; `03-hld-concepts/database-sharding/THEORY.md`
- goal: Unit has no Mermaid diagram. Add one .mmd source (component or class view) and embed or link it where the design is described.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add architecture or class diagram for database-sharding`

### AT-580: HLDC: Add architecture or class diagram for distributed-coordination

- id: AT-580
- status: PLANNED
- type: diagram | wave: W2 | size: S
- depends_on: AT-392, AT-467
- branch: `agent-task/at-580-hldc-add-architecture-or-class-diagram-for-distrib`
- allowed files: `03-hld-concepts/distributed-coordination/diagrams/*.mmd`; `03-hld-concepts/distributed-coordination/THEORY.md`
- goal: Unit has no Mermaid diagram. Add one .mmd source (component or class view) and embed or link it where the design is described.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add architecture or class diagram for distributed-coordination`

### AT-581: HLDC: Add architecture or class diagram for distributed-transactions

- id: AT-581
- status: PLANNED
- type: diagram | wave: W2 | size: S
- depends_on: AT-394, AT-467
- branch: `agent-task/at-581-hldc-add-architecture-or-class-diagram-for-distrib`
- allowed files: `03-hld-concepts/distributed-transactions/diagrams/*.mmd`; `03-hld-concepts/distributed-transactions/THEORY.md`
- goal: Unit has no Mermaid diagram. Add one .mmd source (component or class view) and embed or link it where the design is described.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add architecture or class diagram for distributed-transactions`

### AT-582: HLDC: Add architecture or class diagram for dynamodb

- id: AT-582
- status: PLANNED
- type: diagram | wave: W2 | size: S
- depends_on: AT-398, AT-467
- branch: `agent-task/at-582-hldc-add-architecture-or-class-diagram-for-dynamod`
- allowed files: `03-hld-concepts/dynamodb/diagrams/*.mmd`; `03-hld-concepts/dynamodb/THEORY.md`
- goal: Unit has no Mermaid diagram. Add one .mmd source (component or class view) and embed or link it where the design is described.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add architecture or class diagram for dynamodb`

### AT-583: HLDC: Add architecture or class diagram for flink

- id: AT-583
- status: PLANNED
- type: diagram | wave: W2 | size: S
- depends_on: AT-399, AT-467
- branch: `agent-task/at-583-hldc-add-architecture-or-class-diagram-for-flink`
- allowed files: `03-hld-concepts/flink/diagrams/*.mmd`; `03-hld-concepts/flink/THEORY.md`
- goal: Unit has no Mermaid diagram. Add one .mmd source (component or class view) and embed or link it where the design is described.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add architecture or class diagram for flink`

### AT-584: HLDC: Add architecture or class diagram for idempotency

- id: AT-584
- status: PLANNED
- type: diagram | wave: W2 | size: S
- depends_on: AT-400, AT-467
- branch: `agent-task/at-584-hldc-add-architecture-or-class-diagram-for-idempot`
- allowed files: `03-hld-concepts/idempotency/diagrams/*.mmd`; `03-hld-concepts/idempotency/THEORY.md`
- goal: Unit has no Mermaid diagram. Add one .mmd source (component or class view) and embed or link it where the design is described.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add architecture or class diagram for idempotency`

### AT-585: HLDC: Add architecture or class diagram for large-blob-handling

- id: AT-585
- status: PLANNED
- type: diagram | wave: W2 | size: S
- depends_on: AT-402, AT-467
- branch: `agent-task/at-585-hldc-add-architecture-or-class-diagram-for-large-b`
- allowed files: `03-hld-concepts/large-blob-handling/diagrams/*.mmd`; `03-hld-concepts/large-blob-handling/THEORY.md`
- goal: Unit has no Mermaid diagram. Add one .mmd source (component or class view) and embed or link it where the design is described.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add architecture or class diagram for large-blob-handling`

### AT-586: HLDC: Add missing THEORY.md to mlops

- id: AT-586
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-407, AT-467
- branch: `agent-task/at-586-hldc-add-missing-theory-md-to-mlops`
- allowed files: `03-hld-concepts/mlops/THEORY.md`
- goal: The HLD concept section expects THEORY.md in most units, mlops has none. Write it from the unit own PROBLEM/DESIGN and code, at least 400 words.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add missing THEORY.md to mlops`

### AT-587: HLDC: Add architecture or class diagram for mlops

- id: AT-587
- status: PLANNED
- type: diagram | wave: W2 | size: S
- depends_on: AT-467, AT-586
- branch: `agent-task/at-587-hldc-add-architecture-or-class-diagram-for-mlops`
- allowed files: `03-hld-concepts/mlops/diagrams/*.mmd`; `03-hld-concepts/mlops/README.md`
- goal: Unit has no Mermaid diagram. Add one .mmd source (component or class view) and embed or link it where the design is described.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add architecture or class diagram for mlops`

### AT-588: HLDC: Add architecture or class diagram for monitoring-observability

- id: AT-588
- status: PLANNED
- type: diagram | wave: W2 | size: S
- depends_on: AT-409, AT-467
- branch: `agent-task/at-588-hldc-add-architecture-or-class-diagram-for-monitor`
- allowed files: `03-hld-concepts/monitoring-observability/diagrams/*.mmd`; `03-hld-concepts/monitoring-observability/THEORY.md`
- goal: Unit has no Mermaid diagram. Add one .mmd source (component or class view) and embed or link it where the design is described.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add architecture or class diagram for monitoring-observability`

### AT-589: HLDC: Add architecture or class diagram for multi-region-active-active

- id: AT-589
- status: PLANNED
- type: diagram | wave: W2 | size: S
- depends_on: AT-410, AT-467
- branch: `agent-task/at-589-hldc-add-architecture-or-class-diagram-for-multi-r`
- allowed files: `03-hld-concepts/multi-region-active-active/diagrams/*.mmd`; `03-hld-concepts/multi-region-active-active/THEORY.md`
- goal: Unit has no Mermaid diagram. Add one .mmd source (component or class view) and embed or link it where the design is described.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add architecture or class diagram for multi-region-active-active`

### AT-590: HLDC: Add architecture or class diagram for mysql

- id: AT-590
- status: PLANNED
- type: diagram | wave: W2 | size: S
- depends_on: AT-411, AT-467
- branch: `agent-task/at-590-hldc-add-architecture-or-class-diagram-for-mysql`
- allowed files: `03-hld-concepts/mysql/diagrams/*.mmd`; `03-hld-concepts/mysql/THEORY.md`
- goal: Unit has no Mermaid diagram. Add one .mmd source (component or class view) and embed or link it where the design is described.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add architecture or class diagram for mysql`

### AT-591: HLDC: Add missing THEORY.md to observability

- id: AT-591
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-415, AT-467
- branch: `agent-task/at-591-hldc-add-missing-theory-md-to-observability`
- allowed files: `03-hld-concepts/observability/THEORY.md`
- goal: The HLD concept section expects THEORY.md in most units, observability has none. Write it from the unit own PROBLEM/DESIGN and code, at least 400 words.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add missing THEORY.md to observability`

### AT-592: HLDC: Add architecture or class diagram for observability

- id: AT-592
- status: PLANNED
- type: diagram | wave: W2 | size: S
- depends_on: AT-467, AT-591
- branch: `agent-task/at-592-hldc-add-architecture-or-class-diagram-for-observa`
- allowed files: `03-hld-concepts/observability/diagrams/*.mmd`; `03-hld-concepts/observability/README.md`
- goal: Unit has no Mermaid diagram. Add one .mmd source (component or class view) and embed or link it where the design is described.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add architecture or class diagram for observability`

### AT-593: HLDC: Add architecture or class diagram for relational-databases

- id: AT-593
- status: PLANNED
- type: diagram | wave: W2 | size: S
- depends_on: AT-421, AT-467
- branch: `agent-task/at-593-hldc-add-architecture-or-class-diagram-for-relatio`
- allowed files: `03-hld-concepts/relational-databases/diagrams/*.mmd`; `03-hld-concepts/relational-databases/THEORY.md`
- goal: Unit has no Mermaid diagram. Add one .mmd source (component or class view) and embed or link it where the design is described.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add architecture or class diagram for relational-databases`

### AT-594: HLDC: Add missing THEORY.md to resilience

- id: AT-594
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-422, AT-467
- branch: `agent-task/at-594-hldc-add-missing-theory-md-to-resilience`
- allowed files: `03-hld-concepts/resilience/THEORY.md`
- goal: The HLD concept section expects THEORY.md in most units, resilience has none. Write it from the unit own PROBLEM/DESIGN and code, at least 400 words.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add missing THEORY.md to resilience`

### AT-595: HLDC: Add architecture or class diagram for resilience

- id: AT-595
- status: PLANNED
- type: diagram | wave: W2 | size: S
- depends_on: AT-467, AT-594
- branch: `agent-task/at-595-hldc-add-architecture-or-class-diagram-for-resilie`
- allowed files: `03-hld-concepts/resilience/diagrams/*.mmd`; `03-hld-concepts/resilience/README.md`
- goal: Unit has no Mermaid diagram. Add one .mmd source (component or class view) and embed or link it where the design is described.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add architecture or class diagram for resilience`

### AT-596: HLDC: Add architecture or class diagram for search-systems

- id: AT-596
- status: PLANNED
- type: diagram | wave: W2 | size: S
- depends_on: AT-424, AT-467
- branch: `agent-task/at-596-hldc-add-architecture-or-class-diagram-for-search`
- allowed files: `03-hld-concepts/search-systems/diagrams/*.mmd`; `03-hld-concepts/search-systems/THEORY.md`
- goal: Unit has no Mermaid diagram. Add one .mmd source (component or class view) and embed or link it where the design is described.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add architecture or class diagram for search-systems`

### AT-597: HLDC: Add architecture or class diagram for sql-fundamentals

- id: AT-597
- status: PLANNED
- type: diagram | wave: W2 | size: S
- depends_on: AT-425, AT-467
- branch: `agent-task/at-597-hldc-add-architecture-or-class-diagram-for-sql-fun`
- allowed files: `03-hld-concepts/sql-fundamentals/diagrams/*.mmd`; `03-hld-concepts/sql-fundamentals/THEORY.md`
- goal: Unit has no Mermaid diagram. Add one .mmd source (component or class view) and embed or link it where the design is described.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add architecture or class diagram for sql-fundamentals`

### AT-598: HLDC: Add architecture or class diagram for sql-vs-nosql

- id: AT-598
- status: PLANNED
- type: diagram | wave: W2 | size: S
- depends_on: AT-426, AT-467
- branch: `agent-task/at-598-hldc-add-architecture-or-class-diagram-for-sql-vs`
- allowed files: `03-hld-concepts/sql-vs-nosql/diagrams/*.mmd`; `03-hld-concepts/sql-vs-nosql/THEORY.md`
- goal: Unit has no Mermaid diagram. Add one .mmd source (component or class view) and embed or link it where the design is described.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add architecture or class diagram for sql-vs-nosql`

### AT-599: HLDC: Add architecture or class diagram for stream-processing

- id: AT-599
- status: PLANNED
- type: diagram | wave: W2 | size: S
- depends_on: AT-428, AT-467
- branch: `agent-task/at-599-hldc-add-architecture-or-class-diagram-for-stream`
- allowed files: `03-hld-concepts/stream-processing/diagrams/*.mmd`; `03-hld-concepts/stream-processing/THEORY.md`
- goal: Unit has no Mermaid diagram. Add one .mmd source (component or class view) and embed or link it where the design is described.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add architecture or class diagram for stream-processing`

### AT-600: HLDC: Add architecture or class diagram for zookeeper

- id: AT-600
- status: PLANNED
- type: diagram | wave: W2 | size: S
- depends_on: AT-431, AT-467
- branch: `agent-task/at-600-hldc-add-architecture-or-class-diagram-for-zookeep`
- allowed files: `03-hld-concepts/zookeeper/diagrams/*.mmd`; `03-hld-concepts/zookeeper/THEORY.md`
- goal: Unit has no Mermaid diagram. Add one .mmd source (component or class view) and embed or link it where the design is described.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add architecture or class diagram for zookeeper`
