# W6: New topics (hldc)

75 tasks, first ID AT-2265, last ID AT-2339 (checkpoints may be interleaved). Global rules and the PR template are in [../README.md](../README.md). Each task is one branch, one commit and one PR; touch only the listed files.

### AT-2265: HLDC: New HLD concept bloom-filters: core docs

- id: AT-2265
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2265-hldc-new-hld-concept-bloom-filters-core-docs`
- allowed files: `03-hld-concepts/bloom-filters/README.md`; `03-hld-concepts/bloom-filters/THEORY.md`
- goal: Create the folder with README.md, THEORY.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept bloom-filters: core docs`

### AT-2266: HLDC: New HLD concept bloom-filters: diagrams

- id: AT-2266
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, AT-2265
- branch: `agent-task/at-2266-hldc-new-hld-concept-bloom-filters-diagrams`
- allowed files: `03-hld-concepts/bloom-filters/diagrams/*.mmd`; `03-hld-concepts/bloom-filters/THEORY.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept bloom-filters: diagrams`

### AT-2267: HLDC: New HLD concept bloom-filters: interview Q&A

- id: AT-2267
- status: PLANNED
- type: docs | wave: W6 | size: M
- depends_on: AT-1787, AT-2266
- branch: `agent-task/at-2267-hldc-new-hld-concept-bloom-filters-interview-q-a`
- allowed files: `03-hld-concepts/bloom-filters/INTERVIEW-QA.md`
- goal: At least 12 questions with model answers and follow-ups.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept bloom-filters: interview Q&A`

### AT-2268: HLDC: New HLD concept hyperloglog-and-sketches: core docs

- id: AT-2268
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2268-hldc-new-hld-concept-hyperloglog-and-sketches-core`
- allowed files: `03-hld-concepts/hyperloglog-and-sketches/README.md`; `03-hld-concepts/hyperloglog-and-sketches/THEORY.md`
- goal: Create the folder with README.md, THEORY.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept hyperloglog-and-sketches: core docs`

### AT-2269: HLDC: New HLD concept hyperloglog-and-sketches: diagrams

- id: AT-2269
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, AT-2268
- branch: `agent-task/at-2269-hldc-new-hld-concept-hyperloglog-and-sketches-diag`
- allowed files: `03-hld-concepts/hyperloglog-and-sketches/diagrams/*.mmd`; `03-hld-concepts/hyperloglog-and-sketches/THEORY.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept hyperloglog-and-sketches: diagrams`

### AT-2270: HLDC: New HLD concept hyperloglog-and-sketches: interview Q&A

- id: AT-2270
- status: PLANNED
- type: docs | wave: W6 | size: M
- depends_on: AT-1787, AT-2269
- branch: `agent-task/at-2270-hldc-new-hld-concept-hyperloglog-and-sketches-inte`
- allowed files: `03-hld-concepts/hyperloglog-and-sketches/INTERVIEW-QA.md`
- goal: At least 12 questions with model answers and follow-ups.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept hyperloglog-and-sketches: interview Q&A`

### AT-2271: HLDC: New HLD concept gossip-protocols: core docs

- id: AT-2271
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2271-hldc-new-hld-concept-gossip-protocols-core-docs`
- allowed files: `03-hld-concepts/gossip-protocols/README.md`; `03-hld-concepts/gossip-protocols/THEORY.md`
- goal: Create the folder with README.md, THEORY.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept gossip-protocols: core docs`

### AT-2272: HLDC: New HLD concept gossip-protocols: diagrams

- id: AT-2272
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, AT-2271
- branch: `agent-task/at-2272-hldc-new-hld-concept-gossip-protocols-diagrams`
- allowed files: `03-hld-concepts/gossip-protocols/diagrams/*.mmd`; `03-hld-concepts/gossip-protocols/THEORY.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept gossip-protocols: diagrams`

### AT-2273: HLDC: New HLD concept gossip-protocols: interview Q&A

- id: AT-2273
- status: PLANNED
- type: docs | wave: W6 | size: M
- depends_on: AT-1787, AT-2272
- branch: `agent-task/at-2273-hldc-new-hld-concept-gossip-protocols-interview-q`
- allowed files: `03-hld-concepts/gossip-protocols/INTERVIEW-QA.md`
- goal: At least 12 questions with model answers and follow-ups.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept gossip-protocols: interview Q&A`

### AT-2274: HLDC: New HLD concept two-phase-commit: core docs

- id: AT-2274
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2274-hldc-new-hld-concept-two-phase-commit-core-docs`
- allowed files: `03-hld-concepts/two-phase-commit/README.md`; `03-hld-concepts/two-phase-commit/THEORY.md`
- goal: Create the folder with README.md, THEORY.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept two-phase-commit: core docs`

### AT-2275: HLDC: New HLD concept two-phase-commit: diagrams

- id: AT-2275
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, AT-2274
- branch: `agent-task/at-2275-hldc-new-hld-concept-two-phase-commit-diagrams`
- allowed files: `03-hld-concepts/two-phase-commit/diagrams/*.mmd`; `03-hld-concepts/two-phase-commit/THEORY.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept two-phase-commit: diagrams`

### AT-2276: HLDC: New HLD concept two-phase-commit: interview Q&A

- id: AT-2276
- status: PLANNED
- type: docs | wave: W6 | size: M
- depends_on: AT-1787, AT-2275
- branch: `agent-task/at-2276-hldc-new-hld-concept-two-phase-commit-interview-q`
- allowed files: `03-hld-concepts/two-phase-commit/INTERVIEW-QA.md`
- goal: At least 12 questions with model answers and follow-ups.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept two-phase-commit: interview Q&A`

### AT-2277: HLDC: New HLD concept api-versioning-and-evolution: core docs

- id: AT-2277
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2277-hldc-new-hld-concept-api-versioning-and-evolution`
- allowed files: `03-hld-concepts/api-versioning-and-evolution/README.md`; `03-hld-concepts/api-versioning-and-evolution/THEORY.md`
- goal: Create the folder with README.md, THEORY.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept api-versioning-and-evolution: core docs`

### AT-2278: HLDC: New HLD concept api-versioning-and-evolution: diagrams

- id: AT-2278
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, AT-2277
- branch: `agent-task/at-2278-hldc-new-hld-concept-api-versioning-and-evolution`
- allowed files: `03-hld-concepts/api-versioning-and-evolution/diagrams/*.mmd`; `03-hld-concepts/api-versioning-and-evolution/THEORY.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept api-versioning-and-evolution: diagrams`

### AT-2279: HLDC: New HLD concept api-versioning-and-evolution: interview Q&A

- id: AT-2279
- status: PLANNED
- type: docs | wave: W6 | size: M
- depends_on: AT-1787, AT-2278
- branch: `agent-task/at-2279-hldc-new-hld-concept-api-versioning-and-evolution`
- allowed files: `03-hld-concepts/api-versioning-and-evolution/INTERVIEW-QA.md`
- goal: At least 12 questions with model answers and follow-ups.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept api-versioning-and-evolution: interview Q&A`

### AT-2280: HLDC: New HLD concept schema-evolution: core docs

- id: AT-2280
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2280-hldc-new-hld-concept-schema-evolution-core-docs`
- allowed files: `03-hld-concepts/schema-evolution/README.md`; `03-hld-concepts/schema-evolution/THEORY.md`
- goal: Create the folder with README.md, THEORY.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept schema-evolution: core docs`

### AT-2281: HLDC: New HLD concept schema-evolution: diagrams

- id: AT-2281
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, AT-2280
- branch: `agent-task/at-2281-hldc-new-hld-concept-schema-evolution-diagrams`
- allowed files: `03-hld-concepts/schema-evolution/diagrams/*.mmd`; `03-hld-concepts/schema-evolution/THEORY.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept schema-evolution: diagrams`

### AT-2282: HLDC: New HLD concept schema-evolution: interview Q&A

- id: AT-2282
- status: PLANNED
- type: docs | wave: W6 | size: M
- depends_on: AT-1787, AT-2281
- branch: `agent-task/at-2282-hldc-new-hld-concept-schema-evolution-interview-q`
- allowed files: `03-hld-concepts/schema-evolution/INTERVIEW-QA.md`
- goal: At least 12 questions with model answers and follow-ups.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept schema-evolution: interview Q&A`

### AT-2283: HLDC: New HLD concept columnar-storage-olap: core docs

- id: AT-2283
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2283-hldc-new-hld-concept-columnar-storage-olap-core-do`
- allowed files: `03-hld-concepts/columnar-storage-olap/README.md`; `03-hld-concepts/columnar-storage-olap/THEORY.md`
- goal: Create the folder with README.md, THEORY.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept columnar-storage-olap: core docs`

### AT-2284: HLDC: New HLD concept columnar-storage-olap: diagrams

- id: AT-2284
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, AT-2283
- branch: `agent-task/at-2284-hldc-new-hld-concept-columnar-storage-olap-diagram`
- allowed files: `03-hld-concepts/columnar-storage-olap/diagrams/*.mmd`; `03-hld-concepts/columnar-storage-olap/THEORY.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept columnar-storage-olap: diagrams`

### AT-2285: HLDC: New HLD concept columnar-storage-olap: interview Q&A

- id: AT-2285
- status: PLANNED
- type: docs | wave: W6 | size: M
- depends_on: AT-1787, AT-2284
- branch: `agent-task/at-2285-hldc-new-hld-concept-columnar-storage-olap-intervi`
- allowed files: `03-hld-concepts/columnar-storage-olap/INTERVIEW-QA.md`
- goal: At least 12 questions with model answers and follow-ups.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept columnar-storage-olap: interview Q&A`

### AT-2286: HLDC: New HLD concept graph-databases: core docs

- id: AT-2286
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2286-hldc-new-hld-concept-graph-databases-core-docs`
- allowed files: `03-hld-concepts/graph-databases/README.md`; `03-hld-concepts/graph-databases/THEORY.md`
- goal: Create the folder with README.md, THEORY.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept graph-databases: core docs`

### AT-2287: HLDC: New HLD concept graph-databases: diagrams

- id: AT-2287
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, AT-2286
- branch: `agent-task/at-2287-hldc-new-hld-concept-graph-databases-diagrams`
- allowed files: `03-hld-concepts/graph-databases/diagrams/*.mmd`; `03-hld-concepts/graph-databases/THEORY.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept graph-databases: diagrams`

### AT-2288: HLDC: New HLD concept graph-databases: interview Q&A

- id: AT-2288
- status: PLANNED
- type: docs | wave: W6 | size: M
- depends_on: AT-1787, AT-2287
- branch: `agent-task/at-2288-hldc-new-hld-concept-graph-databases-interview-q-a`
- allowed files: `03-hld-concepts/graph-databases/INTERVIEW-QA.md`
- goal: At least 12 questions with model answers and follow-ups.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept graph-databases: interview Q&A`

### AT-2289: HLDC: New HLD concept geohash-quadtree-s2: core docs

- id: AT-2289
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2289-hldc-new-hld-concept-geohash-quadtree-s2-core-docs`
- allowed files: `03-hld-concepts/geohash-quadtree-s2/README.md`; `03-hld-concepts/geohash-quadtree-s2/THEORY.md`
- goal: Create the folder with README.md, THEORY.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept geohash-quadtree-s2: core docs`

### AT-2290: HLDC: New HLD concept geohash-quadtree-s2: diagrams

- id: AT-2290
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, AT-2289
- branch: `agent-task/at-2290-hldc-new-hld-concept-geohash-quadtree-s2-diagrams`
- allowed files: `03-hld-concepts/geohash-quadtree-s2/diagrams/*.mmd`; `03-hld-concepts/geohash-quadtree-s2/THEORY.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept geohash-quadtree-s2: diagrams`

### AT-2291: HLDC: New HLD concept geohash-quadtree-s2: interview Q&A

- id: AT-2291
- status: PLANNED
- type: docs | wave: W6 | size: M
- depends_on: AT-1787, AT-2290
- branch: `agent-task/at-2291-hldc-new-hld-concept-geohash-quadtree-s2-interview`
- allowed files: `03-hld-concepts/geohash-quadtree-s2/INTERVIEW-QA.md`
- goal: At least 12 questions with model answers and follow-ups.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept geohash-quadtree-s2: interview Q&A`

### AT-2292: HLDC: New HLD concept leader-election: core docs

- id: AT-2292
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2292-hldc-new-hld-concept-leader-election-core-docs`
- allowed files: `03-hld-concepts/leader-election/README.md`; `03-hld-concepts/leader-election/THEORY.md`
- goal: Create the folder with README.md, THEORY.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept leader-election: core docs`

### AT-2293: HLDC: New HLD concept leader-election: diagrams

- id: AT-2293
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, AT-2292
- branch: `agent-task/at-2293-hldc-new-hld-concept-leader-election-diagrams`
- allowed files: `03-hld-concepts/leader-election/diagrams/*.mmd`; `03-hld-concepts/leader-election/THEORY.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept leader-election: diagrams`

### AT-2294: HLDC: New HLD concept leader-election: interview Q&A

- id: AT-2294
- status: PLANNED
- type: docs | wave: W6 | size: M
- depends_on: AT-1787, AT-2293
- branch: `agent-task/at-2294-hldc-new-hld-concept-leader-election-interview-q-a`
- allowed files: `03-hld-concepts/leader-election/INTERVIEW-QA.md`
- goal: At least 12 questions with model answers and follow-ups.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept leader-election: interview Q&A`

### AT-2295: HLDC: New HLD concept backpressure-and-load-shedding: core docs

- id: AT-2295
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2295-hldc-new-hld-concept-backpressure-and-load-sheddin`
- allowed files: `03-hld-concepts/backpressure-and-load-shedding/README.md`; `03-hld-concepts/backpressure-and-load-shedding/THEORY.md`
- goal: Create the folder with README.md, THEORY.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept backpressure-and-load-shedding: core docs`

### AT-2296: HLDC: New HLD concept backpressure-and-load-shedding: diagrams

- id: AT-2296
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, AT-2295
- branch: `agent-task/at-2296-hldc-new-hld-concept-backpressure-and-load-sheddin`
- allowed files: `03-hld-concepts/backpressure-and-load-shedding/diagrams/*.mmd`; `03-hld-concepts/backpressure-and-load-shedding/THEORY.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept backpressure-and-load-shedding: diagrams`

### AT-2297: HLDC: New HLD concept backpressure-and-load-shedding: interview Q&A

- id: AT-2297
- status: PLANNED
- type: docs | wave: W6 | size: M
- depends_on: AT-1787, AT-2296
- branch: `agent-task/at-2297-hldc-new-hld-concept-backpressure-and-load-sheddin`
- allowed files: `03-hld-concepts/backpressure-and-load-shedding/INTERVIEW-QA.md`
- goal: At least 12 questions with model answers and follow-ups.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept backpressure-and-load-shedding: interview Q&A`

### AT-2298: HLDC: New HLD concept bulkhead-isolation: core docs

- id: AT-2298
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2298-hldc-new-hld-concept-bulkhead-isolation-core-docs`
- allowed files: `03-hld-concepts/bulkhead-isolation/README.md`; `03-hld-concepts/bulkhead-isolation/THEORY.md`
- goal: Create the folder with README.md, THEORY.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept bulkhead-isolation: core docs`

### AT-2299: HLDC: New HLD concept bulkhead-isolation: diagrams

- id: AT-2299
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, AT-2298
- branch: `agent-task/at-2299-hldc-new-hld-concept-bulkhead-isolation-diagrams`
- allowed files: `03-hld-concepts/bulkhead-isolation/diagrams/*.mmd`; `03-hld-concepts/bulkhead-isolation/THEORY.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept bulkhead-isolation: diagrams`

### AT-2300: HLDC: New HLD concept bulkhead-isolation: interview Q&A

- id: AT-2300
- status: PLANNED
- type: docs | wave: W6 | size: M
- depends_on: AT-1787, AT-2299
- branch: `agent-task/at-2300-hldc-new-hld-concept-bulkhead-isolation-interview`
- allowed files: `03-hld-concepts/bulkhead-isolation/INTERVIEW-QA.md`
- goal: At least 12 questions with model answers and follow-ups.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept bulkhead-isolation: interview Q&A`

### AT-2301: HLDC: New HLD concept multi-tenancy-patterns: core docs

- id: AT-2301
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2301-hldc-new-hld-concept-multi-tenancy-patterns-core-d`
- allowed files: `03-hld-concepts/multi-tenancy-patterns/README.md`; `03-hld-concepts/multi-tenancy-patterns/THEORY.md`
- goal: Create the folder with README.md, THEORY.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept multi-tenancy-patterns: core docs`

### AT-2302: HLDC: New HLD concept multi-tenancy-patterns: diagrams

- id: AT-2302
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, AT-2301
- branch: `agent-task/at-2302-hldc-new-hld-concept-multi-tenancy-patterns-diagra`
- allowed files: `03-hld-concepts/multi-tenancy-patterns/diagrams/*.mmd`; `03-hld-concepts/multi-tenancy-patterns/THEORY.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept multi-tenancy-patterns: diagrams`

### AT-2303: HLDC: New HLD concept multi-tenancy-patterns: interview Q&A

- id: AT-2303
- status: PLANNED
- type: docs | wave: W6 | size: M
- depends_on: AT-1787, AT-2302
- branch: `agent-task/at-2303-hldc-new-hld-concept-multi-tenancy-patterns-interv`
- allowed files: `03-hld-concepts/multi-tenancy-patterns/INTERVIEW-QA.md`
- goal: At least 12 questions with model answers and follow-ups.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept multi-tenancy-patterns: interview Q&A`

### AT-2304: HLDC: New HLD concept zero-trust-networking: core docs

- id: AT-2304
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2304-hldc-new-hld-concept-zero-trust-networking-core-do`
- allowed files: `03-hld-concepts/zero-trust-networking/README.md`; `03-hld-concepts/zero-trust-networking/THEORY.md`
- goal: Create the folder with README.md, THEORY.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept zero-trust-networking: core docs`

### AT-2305: HLDC: New HLD concept zero-trust-networking: diagrams

- id: AT-2305
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, AT-2304
- branch: `agent-task/at-2305-hldc-new-hld-concept-zero-trust-networking-diagram`
- allowed files: `03-hld-concepts/zero-trust-networking/diagrams/*.mmd`; `03-hld-concepts/zero-trust-networking/THEORY.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept zero-trust-networking: diagrams`

### AT-2306: HLDC: New HLD concept zero-trust-networking: interview Q&A

- id: AT-2306
- status: PLANNED
- type: docs | wave: W6 | size: M
- depends_on: AT-1787, AT-2305
- branch: `agent-task/at-2306-hldc-new-hld-concept-zero-trust-networking-intervi`
- allowed files: `03-hld-concepts/zero-trust-networking/INTERVIEW-QA.md`
- goal: At least 12 questions with model answers and follow-ups.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept zero-trust-networking: interview Q&A`

### AT-2307: HLDC: New HLD concept encryption-at-rest-and-in-transit: core docs

- id: AT-2307
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2307-hldc-new-hld-concept-encryption-at-rest-and-in-tra`
- allowed files: `03-hld-concepts/encryption-at-rest-and-in-transit/README.md`; `03-hld-concepts/encryption-at-rest-and-in-transit/THEORY.md`
- goal: Create the folder with README.md, THEORY.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept encryption-at-rest-and-in-transit: core docs`

### AT-2308: HLDC: New HLD concept encryption-at-rest-and-in-transit: diagrams

- id: AT-2308
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, AT-2307
- branch: `agent-task/at-2308-hldc-new-hld-concept-encryption-at-rest-and-in-tra`
- allowed files: `03-hld-concepts/encryption-at-rest-and-in-transit/diagrams/*.mmd`; `03-hld-concepts/encryption-at-rest-and-in-transit/THEORY.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept encryption-at-rest-and-in-transit: diagrams`

### AT-2309: HLDC: New HLD concept encryption-at-rest-and-in-transit: interview Q&A

- id: AT-2309
- status: PLANNED
- type: docs | wave: W6 | size: M
- depends_on: AT-1787, AT-2308
- branch: `agent-task/at-2309-hldc-new-hld-concept-encryption-at-rest-and-in-tra`
- allowed files: `03-hld-concepts/encryption-at-rest-and-in-transit/INTERVIEW-QA.md`
- goal: At least 12 questions with model answers and follow-ups.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept encryption-at-rest-and-in-transit: interview Q&A`

### AT-2310: HLDC: New HLD concept disaster-recovery-rpo-rto: core docs

- id: AT-2310
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2310-hldc-new-hld-concept-disaster-recovery-rpo-rto-cor`
- allowed files: `03-hld-concepts/disaster-recovery-rpo-rto/README.md`; `03-hld-concepts/disaster-recovery-rpo-rto/THEORY.md`
- goal: Create the folder with README.md, THEORY.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept disaster-recovery-rpo-rto: core docs`

### AT-2311: HLDC: New HLD concept disaster-recovery-rpo-rto: diagrams

- id: AT-2311
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, AT-2310
- branch: `agent-task/at-2311-hldc-new-hld-concept-disaster-recovery-rpo-rto-dia`
- allowed files: `03-hld-concepts/disaster-recovery-rpo-rto/diagrams/*.mmd`; `03-hld-concepts/disaster-recovery-rpo-rto/THEORY.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept disaster-recovery-rpo-rto: diagrams`

### AT-2312: HLDC: New HLD concept disaster-recovery-rpo-rto: interview Q&A

- id: AT-2312
- status: PLANNED
- type: docs | wave: W6 | size: M
- depends_on: AT-1787, AT-2311
- branch: `agent-task/at-2312-hldc-new-hld-concept-disaster-recovery-rpo-rto-int`
- allowed files: `03-hld-concepts/disaster-recovery-rpo-rto/INTERVIEW-QA.md`
- goal: At least 12 questions with model answers and follow-ups.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept disaster-recovery-rpo-rto: interview Q&A`

### AT-2313: HLDC: New HLD concept slo-and-error-budgets: core docs

- id: AT-2313
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2313-hldc-new-hld-concept-slo-and-error-budgets-core-do`
- allowed files: `03-hld-concepts/slo-and-error-budgets/README.md`; `03-hld-concepts/slo-and-error-budgets/THEORY.md`
- goal: Create the folder with README.md, THEORY.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept slo-and-error-budgets: core docs`

### AT-2314: HLDC: New HLD concept slo-and-error-budgets: diagrams

- id: AT-2314
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, AT-2313
- branch: `agent-task/at-2314-hldc-new-hld-concept-slo-and-error-budgets-diagram`
- allowed files: `03-hld-concepts/slo-and-error-budgets/diagrams/*.mmd`; `03-hld-concepts/slo-and-error-budgets/THEORY.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept slo-and-error-budgets: diagrams`

### AT-2315: HLDC: New HLD concept slo-and-error-budgets: interview Q&A

- id: AT-2315
- status: PLANNED
- type: docs | wave: W6 | size: M
- depends_on: AT-1787, AT-2314
- branch: `agent-task/at-2315-hldc-new-hld-concept-slo-and-error-budgets-intervi`
- allowed files: `03-hld-concepts/slo-and-error-budgets/INTERVIEW-QA.md`
- goal: At least 12 questions with model answers and follow-ups.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept slo-and-error-budgets: interview Q&A`

### AT-2316: HLDC: New HLD concept chaos-engineering: core docs

- id: AT-2316
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2316-hldc-new-hld-concept-chaos-engineering-core-docs`
- allowed files: `03-hld-concepts/chaos-engineering/README.md`; `03-hld-concepts/chaos-engineering/THEORY.md`
- goal: Create the folder with README.md, THEORY.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept chaos-engineering: core docs`

### AT-2317: HLDC: New HLD concept chaos-engineering: diagrams

- id: AT-2317
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, AT-2316
- branch: `agent-task/at-2317-hldc-new-hld-concept-chaos-engineering-diagrams`
- allowed files: `03-hld-concepts/chaos-engineering/diagrams/*.mmd`; `03-hld-concepts/chaos-engineering/THEORY.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept chaos-engineering: diagrams`

### AT-2318: HLDC: New HLD concept chaos-engineering: interview Q&A

- id: AT-2318
- status: PLANNED
- type: docs | wave: W6 | size: M
- depends_on: AT-1787, AT-2317
- branch: `agent-task/at-2318-hldc-new-hld-concept-chaos-engineering-interview-q`
- allowed files: `03-hld-concepts/chaos-engineering/INTERVIEW-QA.md`
- goal: At least 12 questions with model answers and follow-ups.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept chaos-engineering: interview Q&A`

### AT-2319: HLDC: New HLD concept blue-green-and-canary-deploys: core docs

- id: AT-2319
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2319-hldc-new-hld-concept-blue-green-and-canary-deploys`
- allowed files: `03-hld-concepts/blue-green-and-canary-deploys/README.md`; `03-hld-concepts/blue-green-and-canary-deploys/THEORY.md`
- goal: Create the folder with README.md, THEORY.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept blue-green-and-canary-deploys: core docs`

### AT-2320: HLDC: New HLD concept blue-green-and-canary-deploys: diagrams

- id: AT-2320
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, AT-2319
- branch: `agent-task/at-2320-hldc-new-hld-concept-blue-green-and-canary-deploys`
- allowed files: `03-hld-concepts/blue-green-and-canary-deploys/diagrams/*.mmd`; `03-hld-concepts/blue-green-and-canary-deploys/THEORY.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept blue-green-and-canary-deploys: diagrams`

### AT-2321: HLDC: New HLD concept blue-green-and-canary-deploys: interview Q&A

- id: AT-2321
- status: PLANNED
- type: docs | wave: W6 | size: M
- depends_on: AT-1787, AT-2320
- branch: `agent-task/at-2321-hldc-new-hld-concept-blue-green-and-canary-deploys`
- allowed files: `03-hld-concepts/blue-green-and-canary-deploys/INTERVIEW-QA.md`
- goal: At least 12 questions with model answers and follow-ups.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept blue-green-and-canary-deploys: interview Q&A`

### AT-2322: HLDC: New HLD concept kubernetes-for-designers: core docs

- id: AT-2322
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2322-hldc-new-hld-concept-kubernetes-for-designers-core`
- allowed files: `03-hld-concepts/kubernetes-for-designers/README.md`; `03-hld-concepts/kubernetes-for-designers/THEORY.md`
- goal: Create the folder with README.md, THEORY.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept kubernetes-for-designers: core docs`

### AT-2323: HLDC: New HLD concept kubernetes-for-designers: diagrams

- id: AT-2323
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, AT-2322
- branch: `agent-task/at-2323-hldc-new-hld-concept-kubernetes-for-designers-diag`
- allowed files: `03-hld-concepts/kubernetes-for-designers/diagrams/*.mmd`; `03-hld-concepts/kubernetes-for-designers/THEORY.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept kubernetes-for-designers: diagrams`

### AT-2324: HLDC: New HLD concept kubernetes-for-designers: interview Q&A

- id: AT-2324
- status: PLANNED
- type: docs | wave: W6 | size: M
- depends_on: AT-1787, AT-2323
- branch: `agent-task/at-2324-hldc-new-hld-concept-kubernetes-for-designers-inte`
- allowed files: `03-hld-concepts/kubernetes-for-designers/INTERVIEW-QA.md`
- goal: At least 12 questions with model answers and follow-ups.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept kubernetes-for-designers: interview Q&A`

### AT-2325: HLDC: New HLD concept container-networking: core docs

- id: AT-2325
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2325-hldc-new-hld-concept-container-networking-core-doc`
- allowed files: `03-hld-concepts/container-networking/README.md`; `03-hld-concepts/container-networking/THEORY.md`
- goal: Create the folder with README.md, THEORY.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept container-networking: core docs`

### AT-2326: HLDC: New HLD concept container-networking: diagrams

- id: AT-2326
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, AT-2325
- branch: `agent-task/at-2326-hldc-new-hld-concept-container-networking-diagrams`
- allowed files: `03-hld-concepts/container-networking/diagrams/*.mmd`; `03-hld-concepts/container-networking/THEORY.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept container-networking: diagrams`

### AT-2327: HLDC: New HLD concept container-networking: interview Q&A

- id: AT-2327
- status: PLANNED
- type: docs | wave: W6 | size: M
- depends_on: AT-1787, AT-2326
- branch: `agent-task/at-2327-hldc-new-hld-concept-container-networking-intervie`
- allowed files: `03-hld-concepts/container-networking/INTERVIEW-QA.md`
- goal: At least 12 questions with model answers and follow-ups.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept container-networking: interview Q&A`

### AT-2328: HLDC: New HLD concept data-lakehouse: core docs

- id: AT-2328
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2328-hldc-new-hld-concept-data-lakehouse-core-docs`
- allowed files: `03-hld-concepts/data-lakehouse/README.md`; `03-hld-concepts/data-lakehouse/THEORY.md`
- goal: Create the folder with README.md, THEORY.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept data-lakehouse: core docs`

### AT-2329: HLDC: New HLD concept data-lakehouse: diagrams

- id: AT-2329
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, AT-2328
- branch: `agent-task/at-2329-hldc-new-hld-concept-data-lakehouse-diagrams`
- allowed files: `03-hld-concepts/data-lakehouse/diagrams/*.mmd`; `03-hld-concepts/data-lakehouse/THEORY.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept data-lakehouse: diagrams`

### AT-2330: HLDC: New HLD concept data-lakehouse: interview Q&A

- id: AT-2330
- status: PLANNED
- type: docs | wave: W6 | size: M
- depends_on: AT-1787, AT-2329
- branch: `agent-task/at-2330-hldc-new-hld-concept-data-lakehouse-interview-q-a`
- allowed files: `03-hld-concepts/data-lakehouse/INTERVIEW-QA.md`
- goal: At least 12 questions with model answers and follow-ups.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept data-lakehouse: interview Q&A`

### AT-2331: HLDC: New HLD concept bulk-data-migration: core docs

- id: AT-2331
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2331-hldc-new-hld-concept-bulk-data-migration-core-docs`
- allowed files: `03-hld-concepts/bulk-data-migration/README.md`; `03-hld-concepts/bulk-data-migration/THEORY.md`
- goal: Create the folder with README.md, THEORY.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept bulk-data-migration: core docs`

### AT-2332: HLDC: New HLD concept bulk-data-migration: diagrams

- id: AT-2332
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, AT-2331
- branch: `agent-task/at-2332-hldc-new-hld-concept-bulk-data-migration-diagrams`
- allowed files: `03-hld-concepts/bulk-data-migration/diagrams/*.mmd`; `03-hld-concepts/bulk-data-migration/THEORY.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept bulk-data-migration: diagrams`

### AT-2333: HLDC: New HLD concept bulk-data-migration: interview Q&A

- id: AT-2333
- status: PLANNED
- type: docs | wave: W6 | size: M
- depends_on: AT-1787, AT-2332
- branch: `agent-task/at-2333-hldc-new-hld-concept-bulk-data-migration-interview`
- allowed files: `03-hld-concepts/bulk-data-migration/INTERVIEW-QA.md`
- goal: At least 12 questions with model answers and follow-ups.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept bulk-data-migration: interview Q&A`

### AT-2334: HLDC: New HLD concept cache-stampede-protection: core docs

- id: AT-2334
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2334-hldc-new-hld-concept-cache-stampede-protection-cor`
- allowed files: `03-hld-concepts/cache-stampede-protection/README.md`; `03-hld-concepts/cache-stampede-protection/THEORY.md`
- goal: Create the folder with README.md, THEORY.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept cache-stampede-protection: core docs`

### AT-2335: HLDC: New HLD concept cache-stampede-protection: diagrams

- id: AT-2335
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, AT-2334
- branch: `agent-task/at-2335-hldc-new-hld-concept-cache-stampede-protection-dia`
- allowed files: `03-hld-concepts/cache-stampede-protection/diagrams/*.mmd`; `03-hld-concepts/cache-stampede-protection/THEORY.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept cache-stampede-protection: diagrams`

### AT-2336: HLDC: New HLD concept cache-stampede-protection: interview Q&A

- id: AT-2336
- status: PLANNED
- type: docs | wave: W6 | size: M
- depends_on: AT-1787, AT-2335
- branch: `agent-task/at-2336-hldc-new-hld-concept-cache-stampede-protection-int`
- allowed files: `03-hld-concepts/cache-stampede-protection/INTERVIEW-QA.md`
- goal: At least 12 questions with model answers and follow-ups.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept cache-stampede-protection: interview Q&A`

### AT-2337: HLDC: New HLD concept clock-skew-and-ntp: core docs

- id: AT-2337
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2337-hldc-new-hld-concept-clock-skew-and-ntp-core-docs`
- allowed files: `03-hld-concepts/clock-skew-and-ntp/README.md`; `03-hld-concepts/clock-skew-and-ntp/THEORY.md`
- goal: Create the folder with README.md, THEORY.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept clock-skew-and-ntp: core docs`

### AT-2338: HLDC: New HLD concept clock-skew-and-ntp: diagrams

- id: AT-2338
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, AT-2337
- branch: `agent-task/at-2338-hldc-new-hld-concept-clock-skew-and-ntp-diagrams`
- allowed files: `03-hld-concepts/clock-skew-and-ntp/diagrams/*.mmd`; `03-hld-concepts/clock-skew-and-ntp/THEORY.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept clock-skew-and-ntp: diagrams`

### AT-2339: HLDC: New HLD concept clock-skew-and-ntp: interview Q&A

- id: AT-2339
- status: PLANNED
- type: docs | wave: W6 | size: M
- depends_on: AT-1787, AT-2338
- branch: `agent-task/at-2339-hldc-new-hld-concept-clock-skew-and-ntp-interview`
- allowed files: `03-hld-concepts/clock-skew-and-ntp/INTERVIEW-QA.md`
- goal: At least 12 questions with model answers and follow-ups.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New HLD concept clock-skew-and-ntp: interview Q&A`
