# W1: Heading consistency (gal)

14 tasks, first ID AT-443, last ID AT-456 (checkpoints may be interleaved). Global rules and the PR template are in [../README.md](../README.md). Each task is one branch, one commit and one PR; touch only the listed files.

### AT-443: GAL: Align section headings in ai-safety-guardrails

- id: AT-443
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-443-gal-align-section-headings-in-ai-safety-guardrails`
- allowed files: `06-genai-systems/01-llm-lld-projects/ai-safety-guardrails/APPROACH.md`; `06-genai-systems/01-llm-lld-projects/ai-safety-guardrails/DESIGN.md`; `06-genai-systems/01-llm-lld-projects/ai-safety-guardrails/FOLLOW-UPS.md`; `06-genai-systems/01-llm-lld-projects/ai-safety-guardrails/PROBLEM.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to ai-safety-guardrails: APPROACH.md lacks step 5 handle edge cases, step 3 choose design patterns, step 7 version progression, step 4 design classes; DESIGN.md lacks mermaid class diagram, core classes, diagrams, key design decisions; FOLLOW-UPS.md lacks followup questions, level expectations, questions to ask back; PROBLEM.md lacks constraints  assumptions, clarifying questions to ask. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in ai-safety-guardrails`

### AT-444: GAL: Align section headings in chunker-metadata-indexer

- id: AT-444
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-444-gal-align-section-headings-in-chunker-metadata-ind`
- allowed files: `06-genai-systems/01-llm-lld-projects/chunker-metadata-indexer/FOLLOW-UPS.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to chunker-metadata-indexer: FOLLOW-UPS.md lacks level expectations, questions to ask back. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in chunker-metadata-indexer`

### AT-445: GAL: Align section headings in context-window-manager

- id: AT-445
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-445-gal-align-section-headings-in-context-window-manag`
- allowed files: `06-genai-systems/01-llm-lld-projects/context-window-manager/APPROACH.md`; `06-genai-systems/01-llm-lld-projects/context-window-manager/DESIGN.md`; `06-genai-systems/01-llm-lld-projects/context-window-manager/FOLLOW-UPS.md`; `06-genai-systems/01-llm-lld-projects/context-window-manager/PITFALLS.md`; `06-genai-systems/01-llm-lld-projects/context-window-manager/PROBLEM.md`; `06-genai-systems/01-llm-lld-projects/context-window-manager/RUBRIC.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to context-window-manager: APPROACH.md lacks step 5 handle edge cases, step 3 choose design patterns, step 7 version progression, step 4 design classes; DESIGN.md lacks core classes, diagrams, key design decisions, extension points; FOLLOW-UPS.md lacks interviewer probes to prepare, crosslinks, variants and extensions, followup questions; PITFALLS.md lacks mitigations, common pitfalls, why these fail interviews, crosslinks; PROBLEM.md lacks entities to identify, sample interactions, version roadmap, constraints  assumptions; RUBRIC.md lacks crosslinks, scoring rubric, performance bands. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in context-window-manager`

### AT-446: GAL: Align section headings in conversation-memory-store

- id: AT-446
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-446-gal-align-section-headings-in-conversation-memory`
- allowed files: `06-genai-systems/01-llm-lld-projects/conversation-memory-store/RUBRIC.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to conversation-memory-store: RUBRIC.md lacks scoring rubric, performance bands. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in conversation-memory-store`

### AT-447: GAL: Align section headings in evaluation-harness

- id: AT-447
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-447-gal-align-section-headings-in-evaluation-harness`
- allowed files: `06-genai-systems/01-llm-lld-projects/evaluation-harness/APPROACH.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to evaluation-harness: APPROACH.md lacks code organization. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in evaluation-harness`

### AT-448: GAL: Align section headings in multi-agent-orchestrator

- id: AT-448
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-448-gal-align-section-headings-in-multi-agent-orchestr`
- allowed files: `06-genai-systems/01-llm-lld-projects/multi-agent-orchestrator/APPROACH.md`; `06-genai-systems/01-llm-lld-projects/multi-agent-orchestrator/DESIGN.md`; `06-genai-systems/01-llm-lld-projects/multi-agent-orchestrator/FOLLOW-UPS.md`; `06-genai-systems/01-llm-lld-projects/multi-agent-orchestrator/PITFALLS.md`; `06-genai-systems/01-llm-lld-projects/multi-agent-orchestrator/PROBLEM.md`; `06-genai-systems/01-llm-lld-projects/multi-agent-orchestrator/RUBRIC.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to multi-agent-orchestrator: APPROACH.md lacks step 5 handle edge cases, step 3 choose design patterns, step 7 version progression, step 4 design classes; DESIGN.md lacks mermaid class diagram, core classes, diagrams, key design decisions; FOLLOW-UPS.md lacks variants and extensions, followup questions; PITFALLS.md lacks mitigations, common pitfalls, why these fail interviews, crosslinks; PROBLEM.md lacks functional requirements, nonfunctional requirements, entities to identify, sample interactions; RUBRIC.md lacks crosslinks, scoring rubric, performance bands. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in multi-agent-orchestrator`

### AT-449: GAL: Align section headings in retriever-ranker

- id: AT-449
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-449-gal-align-section-headings-in-retriever-ranker`
- allowed files: `06-genai-systems/01-llm-lld-projects/retriever-ranker/FOLLOW-UPS.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to retriever-ranker: FOLLOW-UPS.md lacks level expectations, questions to ask back. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in retriever-ranker`

### AT-450: GAL: Align section headings in safety-filter-policy-engine

- id: AT-450
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-450-gal-align-section-headings-in-safety-filter-policy`
- allowed files: `06-genai-systems/01-llm-lld-projects/safety-filter-policy-engine/FOLLOW-UPS.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to safety-filter-policy-engine: FOLLOW-UPS.md lacks level expectations, questions to ask back. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in safety-filter-policy-engine`

### AT-451: GAL: Align section headings in semantic-embedding-cache

- id: AT-451
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-451-gal-align-section-headings-in-semantic-embedding-c`
- allowed files: `06-genai-systems/01-llm-lld-projects/semantic-embedding-cache/APPROACH.md`; `06-genai-systems/01-llm-lld-projects/semantic-embedding-cache/DESIGN.md`; `06-genai-systems/01-llm-lld-projects/semantic-embedding-cache/FOLLOW-UPS.md`; `06-genai-systems/01-llm-lld-projects/semantic-embedding-cache/PITFALLS.md`; `06-genai-systems/01-llm-lld-projects/semantic-embedding-cache/PROBLEM.md`; `06-genai-systems/01-llm-lld-projects/semantic-embedding-cache/RUBRIC.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to semantic-embedding-cache: APPROACH.md lacks step 5 handle edge cases, step 3 choose design patterns, step 7 version progression, step 4 design classes; DESIGN.md lacks mermaid class diagram, core classes, diagrams, key design decisions; FOLLOW-UPS.md lacks crosslinks, variants and extensions, followup questions; PITFALLS.md lacks mitigations, common pitfalls, why these fail interviews, crosslinks; PROBLEM.md lacks problem statement, functional requirements, nonfunctional requirements, entities to identify; RUBRIC.md lacks crosslinks, scoring rubric, performance bands. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in semantic-embedding-cache`

### AT-452: GAL: Align section headings in speculative-decoding-cache

- id: AT-452
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-452-gal-align-section-headings-in-speculative-decoding`
- allowed files: `06-genai-systems/01-llm-lld-projects/speculative-decoding-cache/APPROACH.md`; `06-genai-systems/01-llm-lld-projects/speculative-decoding-cache/DESIGN.md`; `06-genai-systems/01-llm-lld-projects/speculative-decoding-cache/FOLLOW-UPS.md`; `06-genai-systems/01-llm-lld-projects/speculative-decoding-cache/PITFALLS.md`; `06-genai-systems/01-llm-lld-projects/speculative-decoding-cache/PROBLEM.md`; `06-genai-systems/01-llm-lld-projects/speculative-decoding-cache/RUBRIC.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to speculative-decoding-cache: APPROACH.md lacks step 5 handle edge cases, step 3 choose design patterns, step 7 version progression, step 4 design classes; DESIGN.md lacks mermaid class diagram, core classes, diagrams, key design decisions; FOLLOW-UPS.md lacks crosslinks, variants and extensions, followup questions; PITFALLS.md lacks mitigations, common pitfalls, why these fail interviews, crosslinks; PROBLEM.md lacks problem statement, functional requirements, nonfunctional requirements, entities to identify; RUBRIC.md lacks crosslinks, scoring rubric, performance bands. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in speculative-decoding-cache`

### AT-453: GAL: Align section headings in streaming-token-aggregator

- id: AT-453
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-453-gal-align-section-headings-in-streaming-token-aggr`
- allowed files: `06-genai-systems/01-llm-lld-projects/streaming-token-aggregator/APPROACH.md`; `06-genai-systems/01-llm-lld-projects/streaming-token-aggregator/DESIGN.md`; `06-genai-systems/01-llm-lld-projects/streaming-token-aggregator/FOLLOW-UPS.md`; `06-genai-systems/01-llm-lld-projects/streaming-token-aggregator/PITFALLS.md`; `06-genai-systems/01-llm-lld-projects/streaming-token-aggregator/PROBLEM.md`; `06-genai-systems/01-llm-lld-projects/streaming-token-aggregator/RUBRIC.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to streaming-token-aggregator: APPROACH.md lacks step 5 handle edge cases, step 3 choose design patterns, step 7 version progression, step 4 design classes; DESIGN.md lacks mermaid class diagram, core classes, diagrams, key design decisions; FOLLOW-UPS.md lacks interviewer probes to prepare, crosslinks, variants and extensions, followup questions; PITFALLS.md lacks mitigations, common pitfalls, why these fail interviews, crosslinks; PROBLEM.md lacks problem statement, functional requirements, nonfunctional requirements, entities to identify; RUBRIC.md lacks crosslinks, scoring rubric, performance bands. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in streaming-token-aggregator`

### AT-454: GAL: Align section headings in token-streaming-server

- id: AT-454
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-454-gal-align-section-headings-in-token-streaming-serv`
- allowed files: `06-genai-systems/01-llm-lld-projects/token-streaming-server/APPROACH.md`; `06-genai-systems/01-llm-lld-projects/token-streaming-server/DESIGN.md`; `06-genai-systems/01-llm-lld-projects/token-streaming-server/FOLLOW-UPS.md`; `06-genai-systems/01-llm-lld-projects/token-streaming-server/PITFALLS.md`; `06-genai-systems/01-llm-lld-projects/token-streaming-server/PROBLEM.md`; `06-genai-systems/01-llm-lld-projects/token-streaming-server/RUBRIC.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to token-streaming-server: APPROACH.md lacks step 5 handle edge cases, step 3 choose design patterns, step 7 version progression, step 4 design classes; DESIGN.md lacks mermaid class diagram, core classes, diagrams, key design decisions; FOLLOW-UPS.md lacks interviewer probes to prepare, crosslinks, variants and extensions, followup questions; PITFALLS.md lacks mitigations, common pitfalls, why these fail interviews, crosslinks; PROBLEM.md lacks problem statement, functional requirements, nonfunctional requirements, entities to identify; RUBRIC.md lacks crosslinks, scoring rubric, performance bands. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in token-streaming-server`

### AT-455: GAL: Align section headings in tool-router

- id: AT-455
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-455-gal-align-section-headings-in-tool-router`
- allowed files: `06-genai-systems/01-llm-lld-projects/tool-router/FOLLOW-UPS.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to tool-router: FOLLOW-UPS.md lacks level expectations, questions to ask back. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in tool-router`

### AT-456: GAL: Align section headings in vector-store-inverted-index

- id: AT-456
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-456-gal-align-section-headings-in-vector-store-inverte`
- allowed files: `06-genai-systems/01-llm-lld-projects/vector-store-inverted-index/APPROACH.md`; `06-genai-systems/01-llm-lld-projects/vector-store-inverted-index/DESIGN.md`; `06-genai-systems/01-llm-lld-projects/vector-store-inverted-index/FOLLOW-UPS.md`; `06-genai-systems/01-llm-lld-projects/vector-store-inverted-index/PITFALLS.md`; `06-genai-systems/01-llm-lld-projects/vector-store-inverted-index/PROBLEM.md`; `06-genai-systems/01-llm-lld-projects/vector-store-inverted-index/RUBRIC.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to vector-store-inverted-index: APPROACH.md lacks step 5 handle edge cases, step 3 choose design patterns, step 7 version progression, step 4 design classes; DESIGN.md lacks mermaid class diagram, core classes, diagrams, key design decisions; FOLLOW-UPS.md lacks interviewer probes to prepare, crosslinks, variants and extensions, followup questions; PITFALLS.md lacks mitigations, common pitfalls, why these fail interviews, crosslinks; PROBLEM.md lacks problem statement, functional requirements, nonfunctional requirements, entities to identify; RUBRIC.md lacks crosslinks, scoring rubric, performance bands. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in vector-store-inverted-index`
