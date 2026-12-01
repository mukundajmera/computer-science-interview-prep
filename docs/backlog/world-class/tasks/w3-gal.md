# W3: Depth content (gal)

29 tasks, first ID AT-958, last ID AT-986 (checkpoints may be interleaved). Global rules and the PR template are in [../README.md](../README.md). Each task is one branch, one commit and one PR; touch only the listed files.

### AT-958: GAL: Deepen FOLLOW-UPS.md in ai-safety-guardrails (262 words now)

- id: AT-958
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-443, AT-632
- branch: `agent-task/at-958-gal-deepen-follow-ups-md-in-ai-safety-guardrails-2`
- allowed files: `06-genai-systems/01-llm-lld-projects/ai-safety-guardrails/FOLLOW-UPS.md`
- goal: Currently 262 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen FOLLOW-UPS.md in ai-safety-guardrails (262 words now)`

### AT-959: GAL: Deepen README.md in ai-safety-guardrails (76 words now)

- id: AT-959
- status: PLANNED
- type: docs | wave: W3 | size: L
- depends_on: AT-632, AT-958
- branch: `agent-task/at-959-gal-deepen-readme-md-in-ai-safety-guardrails-76-wo`
- allowed files: `06-genai-systems/01-llm-lld-projects/ai-safety-guardrails/README.md`
- goal: Currently 76 words. Review against the section template, then fill actual omissions toward 150 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 150
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen README.md in ai-safety-guardrails (76 words now)`

### AT-960: GAL: Deepen FOLLOW-UPS.md in chunker-metadata-indexer (274 words now)

- id: AT-960
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-444, AT-632
- branch: `agent-task/at-960-gal-deepen-follow-ups-md-in-chunker-metadata-index`
- allowed files: `06-genai-systems/01-llm-lld-projects/chunker-metadata-indexer/FOLLOW-UPS.md`
- goal: Currently 274 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen FOLLOW-UPS.md in chunker-metadata-indexer (274 words now)`

### AT-961: GAL: Deepen PITFALLS.md in chunker-metadata-indexer (387 words now)

- id: AT-961
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-960
- branch: `agent-task/at-961-gal-deepen-pitfalls-md-in-chunker-metadata-indexer`
- allowed files: `06-genai-systems/01-llm-lld-projects/chunker-metadata-indexer/PITFALLS.md`
- goal: Currently 387 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PITFALLS.md in chunker-metadata-indexer (387 words now)`

### AT-962: GAL: Deepen RUBRIC.md in chunker-metadata-indexer (211 words now)

- id: AT-962
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-961
- branch: `agent-task/at-962-gal-deepen-rubric-md-in-chunker-metadata-indexer-2`
- allowed files: `06-genai-systems/01-llm-lld-projects/chunker-metadata-indexer/RUBRIC.md`
- goal: Currently 211 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen RUBRIC.md in chunker-metadata-indexer (211 words now)`

### AT-963: GAL: Deepen FOLLOW-UPS.md in context-window-manager (308 words now)

- id: AT-963
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-445, AT-632
- branch: `agent-task/at-963-gal-deepen-follow-ups-md-in-context-window-manager`
- allowed files: `06-genai-systems/01-llm-lld-projects/context-window-manager/FOLLOW-UPS.md`
- goal: Currently 308 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen FOLLOW-UPS.md in context-window-manager (308 words now)`

### AT-964: GAL: Deepen PITFALLS.md in context-window-manager (317 words now)

- id: AT-964
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-445, AT-632, AT-963
- branch: `agent-task/at-964-gal-deepen-pitfalls-md-in-context-window-manager-3`
- allowed files: `06-genai-systems/01-llm-lld-projects/context-window-manager/PITFALLS.md`
- goal: Currently 317 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PITFALLS.md in context-window-manager (317 words now)`

### AT-965: GAL: Deepen README.md in context-window-manager (77 words now)

- id: AT-965
- status: PLANNED
- type: docs | wave: W3 | size: L
- depends_on: AT-632, AT-964
- branch: `agent-task/at-965-gal-deepen-readme-md-in-context-window-manager-77`
- allowed files: `06-genai-systems/01-llm-lld-projects/context-window-manager/README.md`
- goal: Currently 77 words. Review against the section template, then fill actual omissions toward 150 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 150
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen README.md in context-window-manager (77 words now)`

### AT-966: GAL: Deepen RUBRIC.md in context-window-manager (330 words now)

- id: AT-966
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-445, AT-632, AT-965
- branch: `agent-task/at-966-gal-deepen-rubric-md-in-context-window-manager-330`
- allowed files: `06-genai-systems/01-llm-lld-projects/context-window-manager/RUBRIC.md`
- goal: Currently 330 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen RUBRIC.md in context-window-manager (330 words now)`

### AT-967: GAL: Deepen PITFALLS.md in conversation-memory-store (146 words now)

- id: AT-967
- status: PLANNED
- type: docs | wave: W3 | size: L
- depends_on: AT-446, AT-632
- branch: `agent-task/at-967-gal-deepen-pitfalls-md-in-conversation-memory-stor`
- allowed files: `06-genai-systems/01-llm-lld-projects/conversation-memory-store/PITFALLS.md`
- goal: Currently 146 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PITFALLS.md in conversation-memory-store (146 words now)`

### AT-968: GAL: Deepen README.md in conversation-memory-store (75 words now)

- id: AT-968
- status: PLANNED
- type: docs | wave: W3 | size: L
- depends_on: AT-632, AT-967
- branch: `agent-task/at-968-gal-deepen-readme-md-in-conversation-memory-store`
- allowed files: `06-genai-systems/01-llm-lld-projects/conversation-memory-store/README.md`
- goal: Currently 75 words. Review against the section template, then fill actual omissions toward 150 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 150
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen README.md in conversation-memory-store (75 words now)`

### AT-969: GAL: Deepen RUBRIC.md in embedding-service (200 words now)

- id: AT-969
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-276, AT-632
- branch: `agent-task/at-969-gal-deepen-rubric-md-in-embedding-service-200-word`
- allowed files: `06-genai-systems/01-llm-lld-projects/embedding-service/RUBRIC.md`
- goal: Currently 200 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen RUBRIC.md in embedding-service (200 words now)`

### AT-970: GAL: Deepen RUBRIC.md in evaluation-harness (201 words now)

- id: AT-970
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-447, AT-632
- branch: `agent-task/at-970-gal-deepen-rubric-md-in-evaluation-harness-201-wor`
- allowed files: `06-genai-systems/01-llm-lld-projects/evaluation-harness/RUBRIC.md`
- goal: Currently 201 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen RUBRIC.md in evaluation-harness (201 words now)`

### AT-971: GAL: Deepen RUBRIC.md in prompt-builder (186 words now)

- id: AT-971
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-276, AT-632
- branch: `agent-task/at-971-gal-deepen-rubric-md-in-prompt-builder-186-words-n`
- allowed files: `06-genai-systems/01-llm-lld-projects/prompt-builder/RUBRIC.md`
- goal: Currently 186 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen RUBRIC.md in prompt-builder (186 words now)`

### AT-972: GAL: Deepen FOLLOW-UPS.md in retriever-ranker (344 words now)

- id: AT-972
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-449, AT-632
- branch: `agent-task/at-972-gal-deepen-follow-ups-md-in-retriever-ranker-344-w`
- allowed files: `06-genai-systems/01-llm-lld-projects/retriever-ranker/FOLLOW-UPS.md`
- goal: Currently 344 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen FOLLOW-UPS.md in retriever-ranker (344 words now)`

### AT-973: GAL: Deepen PITFALLS.md in retriever-ranker (391 words now)

- id: AT-973
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-972
- branch: `agent-task/at-973-gal-deepen-pitfalls-md-in-retriever-ranker-391-wor`
- allowed files: `06-genai-systems/01-llm-lld-projects/retriever-ranker/PITFALLS.md`
- goal: Currently 391 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PITFALLS.md in retriever-ranker (391 words now)`

### AT-974: GAL: Deepen RUBRIC.md in retriever-ranker (189 words now)

- id: AT-974
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-973
- branch: `agent-task/at-974-gal-deepen-rubric-md-in-retriever-ranker-189-words`
- allowed files: `06-genai-systems/01-llm-lld-projects/retriever-ranker/RUBRIC.md`
- goal: Currently 189 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen RUBRIC.md in retriever-ranker (189 words now)`

### AT-975: GAL: Deepen FOLLOW-UPS.md in safety-filter-policy-engine (295 words now)

- id: AT-975
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-450, AT-632
- branch: `agent-task/at-975-gal-deepen-follow-ups-md-in-safety-filter-policy-e`
- allowed files: `06-genai-systems/01-llm-lld-projects/safety-filter-policy-engine/FOLLOW-UPS.md`
- goal: Currently 295 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen FOLLOW-UPS.md in safety-filter-policy-engine (295 words now)`

### AT-976: GAL: Deepen PITFALLS.md in semantic-embedding-cache (318 words now)

- id: AT-976
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-451, AT-603, AT-632
- branch: `agent-task/at-976-gal-deepen-pitfalls-md-in-semantic-embedding-cache`
- allowed files: `06-genai-systems/01-llm-lld-projects/semantic-embedding-cache/PITFALLS.md`
- goal: Currently 318 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PITFALLS.md in semantic-embedding-cache (318 words now)`

### AT-977: GAL: Deepen PROBLEM.md in semantic-embedding-cache (305 words now)

- id: AT-977
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-451, AT-632, AT-976
- branch: `agent-task/at-977-gal-deepen-problem-md-in-semantic-embedding-cache`
- allowed files: `06-genai-systems/01-llm-lld-projects/semantic-embedding-cache/PROBLEM.md`
- goal: Currently 305 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PROBLEM.md in semantic-embedding-cache (305 words now)`

### AT-978: GAL: Deepen README.md in semantic-embedding-cache (89 words now)

- id: AT-978
- status: PLANNED
- type: docs | wave: W3 | size: L
- depends_on: AT-632, AT-977
- branch: `agent-task/at-978-gal-deepen-readme-md-in-semantic-embedding-cache-8`
- allowed files: `06-genai-systems/01-llm-lld-projects/semantic-embedding-cache/README.md`
- goal: Currently 89 words. Review against the section template, then fill actual omissions toward 150 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 150
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen README.md in semantic-embedding-cache (89 words now)`

### AT-979: GAL: Deepen RUBRIC.md in semantic-embedding-cache (329 words now)

- id: AT-979
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-451, AT-632, AT-978
- branch: `agent-task/at-979-gal-deepen-rubric-md-in-semantic-embedding-cache-3`
- allowed files: `06-genai-systems/01-llm-lld-projects/semantic-embedding-cache/RUBRIC.md`
- goal: Currently 329 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen RUBRIC.md in semantic-embedding-cache (329 words now)`

### AT-980: GAL: Deepen README.md in speculative-decoding-cache (91 words now)

- id: AT-980
- status: PLANNED
- type: docs | wave: W3 | size: L
- depends_on: AT-452, AT-632
- branch: `agent-task/at-980-gal-deepen-readme-md-in-speculative-decoding-cache`
- allowed files: `06-genai-systems/01-llm-lld-projects/speculative-decoding-cache/README.md`
- goal: Currently 91 words. Review against the section template, then fill actual omissions toward 150 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 150
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen README.md in speculative-decoding-cache (91 words now)`

### AT-981: GAL: Deepen README.md in streaming-token-aggregator (98 words now)

- id: AT-981
- status: PLANNED
- type: docs | wave: W3 | size: L
- depends_on: AT-453, AT-632
- branch: `agent-task/at-981-gal-deepen-readme-md-in-streaming-token-aggregator`
- allowed files: `06-genai-systems/01-llm-lld-projects/streaming-token-aggregator/README.md`
- goal: Currently 98 words. Review against the section template, then fill actual omissions toward 150 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 150
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen README.md in streaming-token-aggregator (98 words now)`

### AT-982: GAL: Deepen README.md in token-streaming-server (113 words now)

- id: AT-982
- status: PLANNED
- type: docs | wave: W3 | size: L
- depends_on: AT-604, AT-632
- branch: `agent-task/at-982-gal-deepen-readme-md-in-token-streaming-server-113`
- allowed files: `06-genai-systems/01-llm-lld-projects/token-streaming-server/README.md`
- goal: Currently 113 words. Review against the section template, then fill actual omissions toward 150 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 150
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen README.md in token-streaming-server (113 words now)`

### AT-983: GAL: Deepen RUBRIC.md in tool-router (217 words now)

- id: AT-983
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-455, AT-632
- branch: `agent-task/at-983-gal-deepen-rubric-md-in-tool-router-217-words-now`
- allowed files: `06-genai-systems/01-llm-lld-projects/tool-router/RUBRIC.md`
- goal: Currently 217 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen RUBRIC.md in tool-router (217 words now)`

### AT-984: GAL: Deepen APPROACH.md in vector-store-inverted-index (357 words now)

- id: AT-984
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-456, AT-632
- branch: `agent-task/at-984-gal-deepen-approach-md-in-vector-store-inverted-in`
- allowed files: `06-genai-systems/01-llm-lld-projects/vector-store-inverted-index/APPROACH.md`
- goal: Currently 357 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen APPROACH.md in vector-store-inverted-index (357 words now)`

### AT-985: GAL: Deepen FOLLOW-UPS.md in vector-store-inverted-index (381 words now)

- id: AT-985
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-456, AT-632, AT-984
- branch: `agent-task/at-985-gal-deepen-follow-ups-md-in-vector-store-inverted`
- allowed files: `06-genai-systems/01-llm-lld-projects/vector-store-inverted-index/FOLLOW-UPS.md`
- goal: Currently 381 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen FOLLOW-UPS.md in vector-store-inverted-index (381 words now)`

### AT-986: GAL: Deepen README.md in vector-store-inverted-index (106 words now)

- id: AT-986
- status: PLANNED
- type: docs | wave: W3 | size: L
- depends_on: AT-632, AT-985
- branch: `agent-task/at-986-gal-deepen-readme-md-in-vector-store-inverted-inde`
- allowed files: `06-genai-systems/01-llm-lld-projects/vector-store-inverted-index/README.md`
- goal: Currently 106 words. Review against the section template, then fill actual omissions toward 150 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 150
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen README.md in vector-store-inverted-index (106 words now)`
