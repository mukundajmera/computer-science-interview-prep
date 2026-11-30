# W1: Heading consistency (hldc)

53 tasks, first ID AT-379, last ID AT-431 (checkpoints may be interleaved). Global rules and the PR template are in [../README.md](../README.md). Each task is one branch, one commit and one PR; touch only the listed files.

### AT-379: HLDC: Align section headings in api-design

- id: AT-379
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-379-hldc-align-section-headings-in-api-design`
- allowed files: `03-hld-concepts/api-design/INTERVIEW-QA.md`; `03-hld-concepts/api-design/THEORY.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to api-design: INTERVIEW-QA.md lacks basic questions, intermediate questions; THEORY.md lacks what is it. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in api-design`

### AT-380: HLDC: Align section headings in api-gateway

- id: AT-380
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-380-hldc-align-section-headings-in-api-gateway`
- allowed files: `03-hld-concepts/api-gateway/THEORY.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to api-gateway: THEORY.md lacks diagrams, what is it. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in api-gateway`

### AT-381: HLDC: Align section headings in cache-invalidation-patterns

- id: AT-381
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-381-hldc-align-section-headings-in-cache-invalidation`
- allowed files: `03-hld-concepts/cache-invalidation-patterns/INTERVIEW-QA.md`; `03-hld-concepts/cache-invalidation-patterns/THEORY.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to cache-invalidation-patterns: INTERVIEW-QA.md lacks basic questions, intermediate questions; THEORY.md lacks what is it. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in cache-invalidation-patterns`

### AT-382: HLDC: Align section headings in caching

- id: AT-382
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-382-hldc-align-section-headings-in-caching`
- allowed files: `03-hld-concepts/caching/INTERVIEW-QA.md`; `03-hld-concepts/caching/THEORY.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to caching: INTERVIEW-QA.md lacks basic questions, intermediate questions; THEORY.md lacks what is it. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in caching`

### AT-383: HLDC: Align section headings in cap-theorem

- id: AT-383
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-383-hldc-align-section-headings-in-cap-theorem`
- allowed files: `03-hld-concepts/cap-theorem/THEORY.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to cap-theorem: THEORY.md lacks diagrams. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in cap-theorem`

### AT-384: HLDC: Align section headings in cassandra

- id: AT-384
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-384-hldc-align-section-headings-in-cassandra`
- allowed files: `03-hld-concepts/cassandra/THEORY.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to cassandra: THEORY.md lacks diagrams. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in cassandra`

### AT-385: HLDC: Align section headings in consistent-hashing

- id: AT-385
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-385-hldc-align-section-headings-in-consistent-hashing`
- allowed files: `03-hld-concepts/consistent-hashing/THEORY.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to consistent-hashing: THEORY.md lacks diagrams. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in consistent-hashing`

### AT-386: HLDC: Align section headings in contention-control

- id: AT-386
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-386-hldc-align-section-headings-in-contention-control`
- allowed files: `03-hld-concepts/contention-control/THEORY.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to contention-control: THEORY.md lacks diagrams. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in contention-control`

### AT-387: HLDC: Align section headings in data-partitioning

- id: AT-387
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-387-hldc-align-section-headings-in-data-partitioning`
- allowed files: `03-hld-concepts/data-partitioning/INTERVIEW-QA.md`; `03-hld-concepts/data-partitioning/THEORY.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to data-partitioning: INTERVIEW-QA.md lacks basic questions, intermediate questions; THEORY.md lacks diagrams, what is it. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in data-partitioning`

### AT-388: HLDC: Align section headings in database-isolation-levels

- id: AT-388
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-388-hldc-align-section-headings-in-database-isolation`
- allowed files: `03-hld-concepts/database-isolation-levels/INTERVIEW-QA.md`; `03-hld-concepts/database-isolation-levels/THEORY.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to database-isolation-levels: INTERVIEW-QA.md lacks basic questions, intermediate questions; THEORY.md lacks what is it. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in database-isolation-levels`

### AT-389: HLDC: Align section headings in database-live-resharding

- id: AT-389
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-389-hldc-align-section-headings-in-database-live-resha`
- allowed files: `03-hld-concepts/database-live-resharding/INTERVIEW-QA.md`; `03-hld-concepts/database-live-resharding/THEORY.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to database-live-resharding: INTERVIEW-QA.md lacks basic questions, intermediate questions; THEORY.md lacks what is it. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in database-live-resharding`

### AT-390: HLDC: Align section headings in database-sharding

- id: AT-390
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-390-hldc-align-section-headings-in-database-sharding`
- allowed files: `03-hld-concepts/database-sharding/THEORY.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to database-sharding: THEORY.md lacks diagrams. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in database-sharding`

### AT-391: HLDC: Align section headings in distributed-consensus-raft

- id: AT-391
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-391-hldc-align-section-headings-in-distributed-consens`
- allowed files: `03-hld-concepts/distributed-consensus-raft/INTERVIEW-QA.md`; `03-hld-concepts/distributed-consensus-raft/THEORY.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to distributed-consensus-raft: INTERVIEW-QA.md lacks basic questions, intermediate questions; THEORY.md lacks what is it. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in distributed-consensus-raft`

### AT-392: HLDC: Align section headings in distributed-coordination

- id: AT-392
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-392-hldc-align-section-headings-in-distributed-coordin`
- allowed files: `03-hld-concepts/distributed-coordination/THEORY.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to distributed-coordination: THEORY.md lacks diagrams. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in distributed-coordination`

### AT-393: HLDC: Align section headings in distributed-rate-limiting-scale

- id: AT-393
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-393-hldc-align-section-headings-in-distributed-rate-li`
- allowed files: `03-hld-concepts/distributed-rate-limiting-scale/INTERVIEW-QA.md`; `03-hld-concepts/distributed-rate-limiting-scale/THEORY.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to distributed-rate-limiting-scale: INTERVIEW-QA.md lacks basic questions, intermediate questions; THEORY.md lacks diagrams, what is it. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in distributed-rate-limiting-scale`

### AT-394: HLDC: Align section headings in distributed-transactions

- id: AT-394
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-394-hldc-align-section-headings-in-distributed-transac`
- allowed files: `03-hld-concepts/distributed-transactions/THEORY.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to distributed-transactions: THEORY.md lacks diagrams. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in distributed-transactions`

### AT-395: HLDC: Align section headings in distributed-transactions-saga-outbox

- id: AT-395
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-395-hldc-align-section-headings-in-distributed-transac`
- allowed files: `03-hld-concepts/distributed-transactions-saga-outbox/INTERVIEW-QA.md`; `03-hld-concepts/distributed-transactions-saga-outbox/THEORY.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to distributed-transactions-saga-outbox: INTERVIEW-QA.md lacks basic questions, intermediate questions; THEORY.md lacks what is it. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in distributed-transactions-saga-outbox`

### AT-396: HLDC: Align section headings in distributed-unique-id

- id: AT-396
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-396-hldc-align-section-headings-in-distributed-unique`
- allowed files: `03-hld-concepts/distributed-unique-id/INTERVIEW-QA.md`; `03-hld-concepts/distributed-unique-id/THEORY.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to distributed-unique-id: INTERVIEW-QA.md lacks basic questions, intermediate questions; THEORY.md lacks diagrams, what is it. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in distributed-unique-id`

### AT-397: HLDC: Align section headings in dns

- id: AT-397
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-397-hldc-align-section-headings-in-dns`
- allowed files: `03-hld-concepts/dns/INTERVIEW-QA.md`; `03-hld-concepts/dns/THEORY.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to dns: INTERVIEW-QA.md lacks basic questions, intermediate questions; THEORY.md lacks what is it. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in dns`

### AT-398: HLDC: Align section headings in dynamodb

- id: AT-398
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-398-hldc-align-section-headings-in-dynamodb`
- allowed files: `03-hld-concepts/dynamodb/THEORY.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to dynamodb: THEORY.md lacks diagrams. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in dynamodb`

### AT-399: HLDC: Align section headings in flink

- id: AT-399
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-399-hldc-align-section-headings-in-flink`
- allowed files: `03-hld-concepts/flink/THEORY.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to flink: THEORY.md lacks diagrams. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in flink`

### AT-400: HLDC: Align section headings in idempotency

- id: AT-400
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-400-hldc-align-section-headings-in-idempotency`
- allowed files: `03-hld-concepts/idempotency/THEORY.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to idempotency: THEORY.md lacks diagrams. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in idempotency`

### AT-401: HLDC: Align section headings in kafka

- id: AT-401
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-401-hldc-align-section-headings-in-kafka`
- allowed files: `03-hld-concepts/kafka/INTERVIEW-QA.md`; `03-hld-concepts/kafka/THEORY.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to kafka: INTERVIEW-QA.md lacks basic questions, intermediate questions; THEORY.md lacks what is it. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in kafka`

### AT-402: HLDC: Align section headings in large-blob-handling

- id: AT-402
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-402-hldc-align-section-headings-in-large-blob-handling`
- allowed files: `03-hld-concepts/large-blob-handling/INTERVIEW-QA.md`; `03-hld-concepts/large-blob-handling/THEORY.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to large-blob-handling: INTERVIEW-QA.md lacks basic questions, intermediate questions; THEORY.md lacks diagrams. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in large-blob-handling`

### AT-403: HLDC: Align section headings in logical-clocks-truetime

- id: AT-403
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-403-hldc-align-section-headings-in-logical-clocks-true`
- allowed files: `03-hld-concepts/logical-clocks-truetime/INTERVIEW-QA.md`; `03-hld-concepts/logical-clocks-truetime/THEORY.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to logical-clocks-truetime: INTERVIEW-QA.md lacks basic questions, intermediate questions; THEORY.md lacks what is it. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in logical-clocks-truetime`

### AT-404: HLDC: Align section headings in long-running-tasks

- id: AT-404
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-404-hldc-align-section-headings-in-long-running-tasks`
- allowed files: `03-hld-concepts/long-running-tasks/INTERVIEW-QA.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to long-running-tasks: INTERVIEW-QA.md lacks basic questions, intermediate questions. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in long-running-tasks`

### AT-405: HLDC: Align section headings in message-queue-evolution

- id: AT-405
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-405-hldc-align-section-headings-in-message-queue-evolu`
- allowed files: `03-hld-concepts/message-queue-evolution/INTERVIEW-QA.md`; `03-hld-concepts/message-queue-evolution/THEORY.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to message-queue-evolution: INTERVIEW-QA.md lacks basic questions, intermediate questions; THEORY.md lacks what is it. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in message-queue-evolution`

### AT-406: HLDC: Align section headings in microservice-security

- id: AT-406
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-406-hldc-align-section-headings-in-microservice-securi`
- allowed files: `03-hld-concepts/microservice-security/INTERVIEW-QA.md`; `03-hld-concepts/microservice-security/THEORY.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to microservice-security: INTERVIEW-QA.md lacks basic questions, intermediate questions; THEORY.md lacks what is it. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in microservice-security`

### AT-407: HLDC: Align section headings in mlops

- id: AT-407
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-407-hldc-align-section-headings-in-mlops`
- allowed files: `03-hld-concepts/mlops/INTERVIEW-QA.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to mlops: INTERVIEW-QA.md lacks basic questions, intermediate questions. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in mlops`

### AT-408: HLDC: Align section headings in mongodb

- id: AT-408
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-408-hldc-align-section-headings-in-mongodb`
- allowed files: `03-hld-concepts/mongodb/INTERVIEW-QA.md`; `03-hld-concepts/mongodb/THEORY.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to mongodb: INTERVIEW-QA.md lacks intermediate questions; THEORY.md lacks what is it. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in mongodb`

### AT-409: HLDC: Align section headings in monitoring-observability

- id: AT-409
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-409-hldc-align-section-headings-in-monitoring-observab`
- allowed files: `03-hld-concepts/monitoring-observability/THEORY.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to monitoring-observability: THEORY.md lacks diagrams. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in monitoring-observability`

### AT-410: HLDC: Align section headings in multi-region-active-active

- id: AT-410
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-410-hldc-align-section-headings-in-multi-region-active`
- allowed files: `03-hld-concepts/multi-region-active-active/INTERVIEW-QA.md`; `03-hld-concepts/multi-region-active-active/THEORY.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to multi-region-active-active: INTERVIEW-QA.md lacks basic questions, intermediate questions; THEORY.md lacks diagrams, what is it. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in multi-region-active-active`

### AT-411: HLDC: Align section headings in mysql

- id: AT-411
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-411-hldc-align-section-headings-in-mysql`
- allowed files: `03-hld-concepts/mysql/THEORY.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to mysql: THEORY.md lacks diagrams, what is it. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in mysql`

### AT-412: HLDC: Align section headings in network-protocol-evolution

- id: AT-412
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-412-hldc-align-section-headings-in-network-protocol-ev`
- allowed files: `03-hld-concepts/network-protocol-evolution/INTERVIEW-QA.md`; `03-hld-concepts/network-protocol-evolution/THEORY.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to network-protocol-evolution: INTERVIEW-QA.md lacks basic questions, intermediate questions; THEORY.md lacks what is it. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in network-protocol-evolution`

### AT-413: HLDC: Align section headings in nosql-databases

- id: AT-413
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-413-hldc-align-section-headings-in-nosql-databases`
- allowed files: `03-hld-concepts/nosql-databases/INTERVIEW-QA.md`; `03-hld-concepts/nosql-databases/THEORY.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to nosql-databases: INTERVIEW-QA.md lacks basic questions, intermediate questions; THEORY.md lacks diagrams, what is it. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in nosql-databases`

### AT-414: HLDC: Align section headings in object-storage

- id: AT-414
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-414-hldc-align-section-headings-in-object-storage`
- allowed files: `03-hld-concepts/object-storage/INTERVIEW-QA.md`; `03-hld-concepts/object-storage/THEORY.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to object-storage: INTERVIEW-QA.md lacks basic questions, intermediate questions; THEORY.md lacks diagrams, what is it. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in object-storage`

### AT-415: HLDC: Align section headings in observability

- id: AT-415
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-415-hldc-align-section-headings-in-observability`
- allowed files: `03-hld-concepts/observability/INTERVIEW-QA.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to observability: INTERVIEW-QA.md lacks basic questions, intermediate questions. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in observability`

### AT-416: HLDC: Align section headings in pacelc-theorem

- id: AT-416
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-416-hldc-align-section-headings-in-pacelc-theorem`
- allowed files: `03-hld-concepts/pacelc-theorem/INTERVIEW-QA.md`; `03-hld-concepts/pacelc-theorem/THEORY.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to pacelc-theorem: INTERVIEW-QA.md lacks basic questions, intermediate questions; THEORY.md lacks diagrams, what is it. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in pacelc-theorem`

### AT-417: HLDC: Align section headings in pattern-selection

- id: AT-417
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-417-hldc-align-section-headings-in-pattern-selection`
- allowed files: `03-hld-concepts/pattern-selection/THEORY.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to pattern-selection: THEORY.md lacks diagrams. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in pattern-selection`

### AT-418: HLDC: Align section headings in postgresql

- id: AT-418
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-418-hldc-align-section-headings-in-postgresql`
- allowed files: `03-hld-concepts/postgresql/INTERVIEW-QA.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to postgresql: INTERVIEW-QA.md lacks basic questions, intermediate questions. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in postgresql`

### AT-419: HLDC: Align section headings in read-scaling

- id: AT-419
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-419-hldc-align-section-headings-in-read-scaling`
- allowed files: `03-hld-concepts/read-scaling/INTERVIEW-QA.md`; `03-hld-concepts/read-scaling/THEORY.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to read-scaling: INTERVIEW-QA.md lacks basic questions, intermediate questions; THEORY.md lacks what is it. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in read-scaling`

### AT-420: HLDC: Align section headings in redis

- id: AT-420
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-420-hldc-align-section-headings-in-redis`
- allowed files: `03-hld-concepts/redis/INTERVIEW-QA.md`; `03-hld-concepts/redis/THEORY.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to redis: INTERVIEW-QA.md lacks basic questions, intermediate questions; THEORY.md lacks what is it. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in redis`

### AT-421: HLDC: Align section headings in relational-databases

- id: AT-421
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-421-hldc-align-section-headings-in-relational-database`
- allowed files: `03-hld-concepts/relational-databases/INTERVIEW-QA.md`; `03-hld-concepts/relational-databases/THEORY.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to relational-databases: INTERVIEW-QA.md lacks basic questions, intermediate questions; THEORY.md lacks diagrams, what is it. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in relational-databases`

### AT-422: HLDC: Align section headings in resilience

- id: AT-422
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-422-hldc-align-section-headings-in-resilience`
- allowed files: `03-hld-concepts/resilience/INTERVIEW-QA.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to resilience: INTERVIEW-QA.md lacks basic questions, intermediate questions. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in resilience`

### AT-423: HLDC: Align section headings in resilience-patterns

- id: AT-423
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-423-hldc-align-section-headings-in-resilience-patterns`
- allowed files: `03-hld-concepts/resilience-patterns/INTERVIEW-QA.md`; `03-hld-concepts/resilience-patterns/THEORY.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to resilience-patterns: INTERVIEW-QA.md lacks basic questions, intermediate questions; THEORY.md lacks diagrams, what is it. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in resilience-patterns`

### AT-424: HLDC: Align section headings in search-systems

- id: AT-424
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-424-hldc-align-section-headings-in-search-systems`
- allowed files: `03-hld-concepts/search-systems/THEORY.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to search-systems: THEORY.md lacks diagrams. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in search-systems`

### AT-425: HLDC: Align section headings in sql-fundamentals

- id: AT-425
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-425-hldc-align-section-headings-in-sql-fundamentals`
- allowed files: `03-hld-concepts/sql-fundamentals/THEORY.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to sql-fundamentals: THEORY.md lacks diagrams. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in sql-fundamentals`

### AT-426: HLDC: Align section headings in sql-vs-nosql

- id: AT-426
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-426-hldc-align-section-headings-in-sql-vs-nosql`
- allowed files: `03-hld-concepts/sql-vs-nosql/INTERVIEW-QA.md`; `03-hld-concepts/sql-vs-nosql/THEORY.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to sql-vs-nosql: INTERVIEW-QA.md lacks basic questions, intermediate questions; THEORY.md lacks diagrams, what is it. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in sql-vs-nosql`

### AT-427: HLDC: Align section headings in storage-engine-internals

- id: AT-427
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-427-hldc-align-section-headings-in-storage-engine-inte`
- allowed files: `03-hld-concepts/storage-engine-internals/INTERVIEW-QA.md`; `03-hld-concepts/storage-engine-internals/THEORY.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to storage-engine-internals: INTERVIEW-QA.md lacks basic questions, intermediate questions; THEORY.md lacks what is it. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in storage-engine-internals`

### AT-428: HLDC: Align section headings in stream-processing

- id: AT-428
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-428-hldc-align-section-headings-in-stream-processing`
- allowed files: `03-hld-concepts/stream-processing/THEORY.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to stream-processing: THEORY.md lacks diagrams. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in stream-processing`

### AT-429: HLDC: Align section headings in websockets

- id: AT-429
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-429-hldc-align-section-headings-in-websockets`
- allowed files: `03-hld-concepts/websockets/INTERVIEW-QA.md`; `03-hld-concepts/websockets/THEORY.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to websockets: INTERVIEW-QA.md lacks basic questions, intermediate questions; THEORY.md lacks what is it. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in websockets`

### AT-430: HLDC: Align section headings in write-scaling

- id: AT-430
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-430-hldc-align-section-headings-in-write-scaling`
- allowed files: `03-hld-concepts/write-scaling/INTERVIEW-QA.md`; `03-hld-concepts/write-scaling/THEORY.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to write-scaling: INTERVIEW-QA.md lacks basic questions, intermediate questions; THEORY.md lacks what is it. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in write-scaling`

### AT-431: HLDC: Align section headings in zookeeper

- id: AT-431
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-431-hldc-align-section-headings-in-zookeeper`
- allowed files: `03-hld-concepts/zookeeper/THEORY.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to zookeeper: THEORY.md lacks diagrams. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in zookeeper`
