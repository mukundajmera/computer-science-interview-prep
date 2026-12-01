# W6: New topics (gac)

60 tasks, first ID AT-2340, last ID AT-2399 (checkpoints may be interleaved). Global rules and the PR template are in [../README.md](../README.md). Each task is one branch, one commit and one PR; touch only the listed files.

### AT-2340: GAC: New GenAI concept structured-output-and-json-mode: core docs

- id: AT-2340
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2340-gac-new-genai-concept-structured-output-and-json-m`
- allowed files: `06-genai-systems/00-concepts/structured-output-and-json-mode/README.md`; `06-genai-systems/00-concepts/structured-output-and-json-mode/THEORY.md`
- goal: Create the folder with README.md, THEORY.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept structured-output-and-json-mode: core docs`

### AT-2341: GAC: New GenAI concept structured-output-and-json-mode: diagrams

- id: AT-2341
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, AT-2340
- branch: `agent-task/at-2341-gac-new-genai-concept-structured-output-and-json-m`
- allowed files: `06-genai-systems/00-concepts/structured-output-and-json-mode/diagrams/*.mmd`; `06-genai-systems/00-concepts/structured-output-and-json-mode/THEORY.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept structured-output-and-json-mode: diagrams`

### AT-2342: GAC: New GenAI concept structured-output-and-json-mode: interview Q&A

- id: AT-2342
- status: PLANNED
- type: docs | wave: W6 | size: M
- depends_on: AT-1787, AT-2341
- branch: `agent-task/at-2342-gac-new-genai-concept-structured-output-and-json-m`
- allowed files: `06-genai-systems/00-concepts/structured-output-and-json-mode/INTERVIEW-QA.md`
- goal: At least 12 questions with model answers and follow-ups.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept structured-output-and-json-mode: interview Q&A`

### AT-2343: GAC: New GenAI concept function-calling-reliability: core docs

- id: AT-2343
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2343-gac-new-genai-concept-function-calling-reliability`
- allowed files: `06-genai-systems/00-concepts/function-calling-reliability/README.md`; `06-genai-systems/00-concepts/function-calling-reliability/THEORY.md`
- goal: Create the folder with README.md, THEORY.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept function-calling-reliability: core docs`

### AT-2344: GAC: New GenAI concept function-calling-reliability: diagrams

- id: AT-2344
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, AT-2343
- branch: `agent-task/at-2344-gac-new-genai-concept-function-calling-reliability`
- allowed files: `06-genai-systems/00-concepts/function-calling-reliability/diagrams/*.mmd`; `06-genai-systems/00-concepts/function-calling-reliability/THEORY.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept function-calling-reliability: diagrams`

### AT-2345: GAC: New GenAI concept function-calling-reliability: interview Q&A

- id: AT-2345
- status: PLANNED
- type: docs | wave: W6 | size: M
- depends_on: AT-1787, AT-2344
- branch: `agent-task/at-2345-gac-new-genai-concept-function-calling-reliability`
- allowed files: `06-genai-systems/00-concepts/function-calling-reliability/INTERVIEW-QA.md`
- goal: At least 12 questions with model answers and follow-ups.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept function-calling-reliability: interview Q&A`

### AT-2346: GAC: New GenAI concept long-context-strategies: core docs

- id: AT-2346
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2346-gac-new-genai-concept-long-context-strategies-core`
- allowed files: `06-genai-systems/00-concepts/long-context-strategies/README.md`; `06-genai-systems/00-concepts/long-context-strategies/THEORY.md`
- goal: Create the folder with README.md, THEORY.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept long-context-strategies: core docs`

### AT-2347: GAC: New GenAI concept long-context-strategies: diagrams

- id: AT-2347
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, AT-2346
- branch: `agent-task/at-2347-gac-new-genai-concept-long-context-strategies-diag`
- allowed files: `06-genai-systems/00-concepts/long-context-strategies/diagrams/*.mmd`; `06-genai-systems/00-concepts/long-context-strategies/THEORY.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept long-context-strategies: diagrams`

### AT-2348: GAC: New GenAI concept long-context-strategies: interview Q&A

- id: AT-2348
- status: PLANNED
- type: docs | wave: W6 | size: M
- depends_on: AT-1787, AT-2347
- branch: `agent-task/at-2348-gac-new-genai-concept-long-context-strategies-inte`
- allowed files: `06-genai-systems/00-concepts/long-context-strategies/INTERVIEW-QA.md`
- goal: At least 12 questions with model answers and follow-ups.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept long-context-strategies: interview Q&A`

### AT-2349: GAC: New GenAI concept multimodal-systems: core docs

- id: AT-2349
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2349-gac-new-genai-concept-multimodal-systems-core-docs`
- allowed files: `06-genai-systems/00-concepts/multimodal-systems/README.md`; `06-genai-systems/00-concepts/multimodal-systems/THEORY.md`
- goal: Create the folder with README.md, THEORY.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept multimodal-systems: core docs`

### AT-2350: GAC: New GenAI concept multimodal-systems: diagrams

- id: AT-2350
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, AT-2349
- branch: `agent-task/at-2350-gac-new-genai-concept-multimodal-systems-diagrams`
- allowed files: `06-genai-systems/00-concepts/multimodal-systems/diagrams/*.mmd`; `06-genai-systems/00-concepts/multimodal-systems/THEORY.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept multimodal-systems: diagrams`

### AT-2351: GAC: New GenAI concept multimodal-systems: interview Q&A

- id: AT-2351
- status: PLANNED
- type: docs | wave: W6 | size: M
- depends_on: AT-1787, AT-2350
- branch: `agent-task/at-2351-gac-new-genai-concept-multimodal-systems-interview`
- allowed files: `06-genai-systems/00-concepts/multimodal-systems/INTERVIEW-QA.md`
- goal: At least 12 questions with model answers and follow-ups.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept multimodal-systems: interview Q&A`

### AT-2352: GAC: New GenAI concept semantic-caching: core docs

- id: AT-2352
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2352-gac-new-genai-concept-semantic-caching-core-docs`
- allowed files: `06-genai-systems/00-concepts/semantic-caching/README.md`; `06-genai-systems/00-concepts/semantic-caching/THEORY.md`
- goal: Create the folder with README.md, THEORY.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept semantic-caching: core docs`

### AT-2353: GAC: New GenAI concept semantic-caching: diagrams

- id: AT-2353
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, AT-2352
- branch: `agent-task/at-2353-gac-new-genai-concept-semantic-caching-diagrams`
- allowed files: `06-genai-systems/00-concepts/semantic-caching/diagrams/*.mmd`; `06-genai-systems/00-concepts/semantic-caching/THEORY.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept semantic-caching: diagrams`

### AT-2354: GAC: New GenAI concept semantic-caching: interview Q&A

- id: AT-2354
- status: PLANNED
- type: docs | wave: W6 | size: M
- depends_on: AT-1787, AT-2353
- branch: `agent-task/at-2354-gac-new-genai-concept-semantic-caching-interview-q`
- allowed files: `06-genai-systems/00-concepts/semantic-caching/INTERVIEW-QA.md`
- goal: At least 12 questions with model answers and follow-ups.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept semantic-caching: interview Q&A`

### AT-2355: GAC: New GenAI concept prompt-injection-defense: core docs

- id: AT-2355
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2355-gac-new-genai-concept-prompt-injection-defense-cor`
- allowed files: `06-genai-systems/00-concepts/prompt-injection-defense/README.md`; `06-genai-systems/00-concepts/prompt-injection-defense/THEORY.md`
- goal: Create the folder with README.md, THEORY.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept prompt-injection-defense: core docs`

### AT-2356: GAC: New GenAI concept prompt-injection-defense: diagrams

- id: AT-2356
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, AT-2355
- branch: `agent-task/at-2356-gac-new-genai-concept-prompt-injection-defense-dia`
- allowed files: `06-genai-systems/00-concepts/prompt-injection-defense/diagrams/*.mmd`; `06-genai-systems/00-concepts/prompt-injection-defense/THEORY.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept prompt-injection-defense: diagrams`

### AT-2357: GAC: New GenAI concept prompt-injection-defense: interview Q&A

- id: AT-2357
- status: PLANNED
- type: docs | wave: W6 | size: M
- depends_on: AT-1787, AT-2356
- branch: `agent-task/at-2357-gac-new-genai-concept-prompt-injection-defense-int`
- allowed files: `06-genai-systems/00-concepts/prompt-injection-defense/INTERVIEW-QA.md`
- goal: At least 12 questions with model answers and follow-ups.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept prompt-injection-defense: interview Q&A`

### AT-2358: GAC: New GenAI concept agent-evaluation: core docs

- id: AT-2358
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2358-gac-new-genai-concept-agent-evaluation-core-docs`
- allowed files: `06-genai-systems/00-concepts/agent-evaluation/README.md`; `06-genai-systems/00-concepts/agent-evaluation/THEORY.md`
- goal: Create the folder with README.md, THEORY.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept agent-evaluation: core docs`

### AT-2359: GAC: New GenAI concept agent-evaluation: diagrams

- id: AT-2359
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, AT-2358
- branch: `agent-task/at-2359-gac-new-genai-concept-agent-evaluation-diagrams`
- allowed files: `06-genai-systems/00-concepts/agent-evaluation/diagrams/*.mmd`; `06-genai-systems/00-concepts/agent-evaluation/THEORY.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept agent-evaluation: diagrams`

### AT-2360: GAC: New GenAI concept agent-evaluation: interview Q&A

- id: AT-2360
- status: PLANNED
- type: docs | wave: W6 | size: M
- depends_on: AT-1787, AT-2359
- branch: `agent-task/at-2360-gac-new-genai-concept-agent-evaluation-interview-q`
- allowed files: `06-genai-systems/00-concepts/agent-evaluation/INTERVIEW-QA.md`
- goal: At least 12 questions with model answers and follow-ups.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept agent-evaluation: interview Q&A`

### AT-2361: GAC: New GenAI concept synthetic-data-generation: core docs

- id: AT-2361
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2361-gac-new-genai-concept-synthetic-data-generation-co`
- allowed files: `06-genai-systems/00-concepts/synthetic-data-generation/README.md`; `06-genai-systems/00-concepts/synthetic-data-generation/THEORY.md`
- goal: Create the folder with README.md, THEORY.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept synthetic-data-generation: core docs`

### AT-2362: GAC: New GenAI concept synthetic-data-generation: diagrams

- id: AT-2362
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, AT-2361
- branch: `agent-task/at-2362-gac-new-genai-concept-synthetic-data-generation-di`
- allowed files: `06-genai-systems/00-concepts/synthetic-data-generation/diagrams/*.mmd`; `06-genai-systems/00-concepts/synthetic-data-generation/THEORY.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept synthetic-data-generation: diagrams`

### AT-2363: GAC: New GenAI concept synthetic-data-generation: interview Q&A

- id: AT-2363
- status: PLANNED
- type: docs | wave: W6 | size: M
- depends_on: AT-1787, AT-2362
- branch: `agent-task/at-2363-gac-new-genai-concept-synthetic-data-generation-in`
- allowed files: `06-genai-systems/00-concepts/synthetic-data-generation/INTERVIEW-QA.md`
- goal: At least 12 questions with model answers and follow-ups.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept synthetic-data-generation: interview Q&A`

### AT-2364: GAC: New GenAI concept model-distillation: core docs

- id: AT-2364
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2364-gac-new-genai-concept-model-distillation-core-docs`
- allowed files: `06-genai-systems/00-concepts/model-distillation/README.md`; `06-genai-systems/00-concepts/model-distillation/THEORY.md`
- goal: Create the folder with README.md, THEORY.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept model-distillation: core docs`

### AT-2365: GAC: New GenAI concept model-distillation: diagrams

- id: AT-2365
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, AT-2364
- branch: `agent-task/at-2365-gac-new-genai-concept-model-distillation-diagrams`
- allowed files: `06-genai-systems/00-concepts/model-distillation/diagrams/*.mmd`; `06-genai-systems/00-concepts/model-distillation/THEORY.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept model-distillation: diagrams`

### AT-2366: GAC: New GenAI concept model-distillation: interview Q&A

- id: AT-2366
- status: PLANNED
- type: docs | wave: W6 | size: M
- depends_on: AT-1787, AT-2365
- branch: `agent-task/at-2366-gac-new-genai-concept-model-distillation-interview`
- allowed files: `06-genai-systems/00-concepts/model-distillation/INTERVIEW-QA.md`
- goal: At least 12 questions with model answers and follow-ups.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept model-distillation: interview Q&A`

### AT-2367: GAC: New GenAI concept quantization-and-pruning: core docs

- id: AT-2367
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2367-gac-new-genai-concept-quantization-and-pruning-cor`
- allowed files: `06-genai-systems/00-concepts/quantization-and-pruning/README.md`; `06-genai-systems/00-concepts/quantization-and-pruning/THEORY.md`
- goal: Create the folder with README.md, THEORY.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept quantization-and-pruning: core docs`

### AT-2368: GAC: New GenAI concept quantization-and-pruning: diagrams

- id: AT-2368
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, AT-2367
- branch: `agent-task/at-2368-gac-new-genai-concept-quantization-and-pruning-dia`
- allowed files: `06-genai-systems/00-concepts/quantization-and-pruning/diagrams/*.mmd`; `06-genai-systems/00-concepts/quantization-and-pruning/THEORY.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept quantization-and-pruning: diagrams`

### AT-2369: GAC: New GenAI concept quantization-and-pruning: interview Q&A

- id: AT-2369
- status: PLANNED
- type: docs | wave: W6 | size: M
- depends_on: AT-1787, AT-2368
- branch: `agent-task/at-2369-gac-new-genai-concept-quantization-and-pruning-int`
- allowed files: `06-genai-systems/00-concepts/quantization-and-pruning/INTERVIEW-QA.md`
- goal: At least 12 questions with model answers and follow-ups.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept quantization-and-pruning: interview Q&A`

### AT-2370: GAC: New GenAI concept mixture-of-experts: core docs

- id: AT-2370
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2370-gac-new-genai-concept-mixture-of-experts-core-docs`
- allowed files: `06-genai-systems/00-concepts/mixture-of-experts/README.md`; `06-genai-systems/00-concepts/mixture-of-experts/THEORY.md`
- goal: Create the folder with README.md, THEORY.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept mixture-of-experts: core docs`

### AT-2371: GAC: New GenAI concept mixture-of-experts: diagrams

- id: AT-2371
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, AT-2370
- branch: `agent-task/at-2371-gac-new-genai-concept-mixture-of-experts-diagrams`
- allowed files: `06-genai-systems/00-concepts/mixture-of-experts/diagrams/*.mmd`; `06-genai-systems/00-concepts/mixture-of-experts/THEORY.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept mixture-of-experts: diagrams`

### AT-2372: GAC: New GenAI concept mixture-of-experts: interview Q&A

- id: AT-2372
- status: PLANNED
- type: docs | wave: W6 | size: M
- depends_on: AT-1787, AT-2371
- branch: `agent-task/at-2372-gac-new-genai-concept-mixture-of-experts-interview`
- allowed files: `06-genai-systems/00-concepts/mixture-of-experts/INTERVIEW-QA.md`
- goal: At least 12 questions with model answers and follow-ups.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept mixture-of-experts: interview Q&A`

### AT-2373: GAC: New GenAI concept rlhf-and-reward-models: core docs

- id: AT-2373
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2373-gac-new-genai-concept-rlhf-and-reward-models-core`
- allowed files: `06-genai-systems/00-concepts/rlhf-and-reward-models/README.md`; `06-genai-systems/00-concepts/rlhf-and-reward-models/THEORY.md`
- goal: Create the folder with README.md, THEORY.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept rlhf-and-reward-models: core docs`

### AT-2374: GAC: New GenAI concept rlhf-and-reward-models: diagrams

- id: AT-2374
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, AT-2373
- branch: `agent-task/at-2374-gac-new-genai-concept-rlhf-and-reward-models-diagr`
- allowed files: `06-genai-systems/00-concepts/rlhf-and-reward-models/diagrams/*.mmd`; `06-genai-systems/00-concepts/rlhf-and-reward-models/THEORY.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept rlhf-and-reward-models: diagrams`

### AT-2375: GAC: New GenAI concept rlhf-and-reward-models: interview Q&A

- id: AT-2375
- status: PLANNED
- type: docs | wave: W6 | size: M
- depends_on: AT-1787, AT-2374
- branch: `agent-task/at-2375-gac-new-genai-concept-rlhf-and-reward-models-inter`
- allowed files: `06-genai-systems/00-concepts/rlhf-and-reward-models/INTERVIEW-QA.md`
- goal: At least 12 questions with model answers and follow-ups.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept rlhf-and-reward-models: interview Q&A`

### AT-2376: GAC: New GenAI concept reranking-and-hybrid-search: core docs

- id: AT-2376
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2376-gac-new-genai-concept-reranking-and-hybrid-search`
- allowed files: `06-genai-systems/00-concepts/reranking-and-hybrid-search/README.md`; `06-genai-systems/00-concepts/reranking-and-hybrid-search/THEORY.md`
- goal: Create the folder with README.md, THEORY.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept reranking-and-hybrid-search: core docs`

### AT-2377: GAC: New GenAI concept reranking-and-hybrid-search: diagrams

- id: AT-2377
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, AT-2376
- branch: `agent-task/at-2377-gac-new-genai-concept-reranking-and-hybrid-search`
- allowed files: `06-genai-systems/00-concepts/reranking-and-hybrid-search/diagrams/*.mmd`; `06-genai-systems/00-concepts/reranking-and-hybrid-search/THEORY.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept reranking-and-hybrid-search: diagrams`

### AT-2378: GAC: New GenAI concept reranking-and-hybrid-search: interview Q&A

- id: AT-2378
- status: PLANNED
- type: docs | wave: W6 | size: M
- depends_on: AT-1787, AT-2377
- branch: `agent-task/at-2378-gac-new-genai-concept-reranking-and-hybrid-search`
- allowed files: `06-genai-systems/00-concepts/reranking-and-hybrid-search/INTERVIEW-QA.md`
- goal: At least 12 questions with model answers and follow-ups.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept reranking-and-hybrid-search: interview Q&A`

### AT-2379: GAC: New GenAI concept graphrag: core docs

- id: AT-2379
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2379-gac-new-genai-concept-graphrag-core-docs`
- allowed files: `06-genai-systems/00-concepts/graphrag/README.md`; `06-genai-systems/00-concepts/graphrag/THEORY.md`
- goal: Create the folder with README.md, THEORY.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept graphrag: core docs`

### AT-2380: GAC: New GenAI concept graphrag: diagrams

- id: AT-2380
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, AT-2379
- branch: `agent-task/at-2380-gac-new-genai-concept-graphrag-diagrams`
- allowed files: `06-genai-systems/00-concepts/graphrag/diagrams/*.mmd`; `06-genai-systems/00-concepts/graphrag/THEORY.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept graphrag: diagrams`

### AT-2381: GAC: New GenAI concept graphrag: interview Q&A

- id: AT-2381
- status: PLANNED
- type: docs | wave: W6 | size: M
- depends_on: AT-1787, AT-2380
- branch: `agent-task/at-2381-gac-new-genai-concept-graphrag-interview-q-a`
- allowed files: `06-genai-systems/00-concepts/graphrag/INTERVIEW-QA.md`
- goal: At least 12 questions with model answers and follow-ups.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept graphrag: interview Q&A`

### AT-2382: GAC: New GenAI concept llm-gateway-design: core docs

- id: AT-2382
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2382-gac-new-genai-concept-llm-gateway-design-core-docs`
- allowed files: `06-genai-systems/00-concepts/llm-gateway-design/README.md`; `06-genai-systems/00-concepts/llm-gateway-design/THEORY.md`
- goal: Create the folder with README.md, THEORY.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept llm-gateway-design: core docs`

### AT-2383: GAC: New GenAI concept llm-gateway-design: diagrams

- id: AT-2383
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, AT-2382
- branch: `agent-task/at-2383-gac-new-genai-concept-llm-gateway-design-diagrams`
- allowed files: `06-genai-systems/00-concepts/llm-gateway-design/diagrams/*.mmd`; `06-genai-systems/00-concepts/llm-gateway-design/THEORY.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept llm-gateway-design: diagrams`

### AT-2384: GAC: New GenAI concept llm-gateway-design: interview Q&A

- id: AT-2384
- status: PLANNED
- type: docs | wave: W6 | size: M
- depends_on: AT-1787, AT-2383
- branch: `agent-task/at-2384-gac-new-genai-concept-llm-gateway-design-interview`
- allowed files: `06-genai-systems/00-concepts/llm-gateway-design/INTERVIEW-QA.md`
- goal: At least 12 questions with model answers and follow-ups.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept llm-gateway-design: interview Q&A`

### AT-2385: GAC: New GenAI concept context-engineering: core docs

- id: AT-2385
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2385-gac-new-genai-concept-context-engineering-core-doc`
- allowed files: `06-genai-systems/00-concepts/context-engineering/README.md`; `06-genai-systems/00-concepts/context-engineering/THEORY.md`
- goal: Create the folder with README.md, THEORY.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept context-engineering: core docs`

### AT-2386: GAC: New GenAI concept context-engineering: diagrams

- id: AT-2386
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, AT-2385
- branch: `agent-task/at-2386-gac-new-genai-concept-context-engineering-diagrams`
- allowed files: `06-genai-systems/00-concepts/context-engineering/diagrams/*.mmd`; `06-genai-systems/00-concepts/context-engineering/THEORY.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept context-engineering: diagrams`

### AT-2387: GAC: New GenAI concept context-engineering: interview Q&A

- id: AT-2387
- status: PLANNED
- type: docs | wave: W6 | size: M
- depends_on: AT-1787, AT-2386
- branch: `agent-task/at-2387-gac-new-genai-concept-context-engineering-intervie`
- allowed files: `06-genai-systems/00-concepts/context-engineering/INTERVIEW-QA.md`
- goal: At least 12 questions with model answers and follow-ups.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept context-engineering: interview Q&A`

### AT-2388: GAC: New GenAI concept guardrail-architectures: core docs

- id: AT-2388
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2388-gac-new-genai-concept-guardrail-architectures-core`
- allowed files: `06-genai-systems/00-concepts/guardrail-architectures/README.md`; `06-genai-systems/00-concepts/guardrail-architectures/THEORY.md`
- goal: Create the folder with README.md, THEORY.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept guardrail-architectures: core docs`

### AT-2389: GAC: New GenAI concept guardrail-architectures: diagrams

- id: AT-2389
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, AT-2388
- branch: `agent-task/at-2389-gac-new-genai-concept-guardrail-architectures-diag`
- allowed files: `06-genai-systems/00-concepts/guardrail-architectures/diagrams/*.mmd`; `06-genai-systems/00-concepts/guardrail-architectures/THEORY.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept guardrail-architectures: diagrams`

### AT-2390: GAC: New GenAI concept guardrail-architectures: interview Q&A

- id: AT-2390
- status: PLANNED
- type: docs | wave: W6 | size: M
- depends_on: AT-1787, AT-2389
- branch: `agent-task/at-2390-gac-new-genai-concept-guardrail-architectures-inte`
- allowed files: `06-genai-systems/00-concepts/guardrail-architectures/INTERVIEW-QA.md`
- goal: At least 12 questions with model answers and follow-ups.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept guardrail-architectures: interview Q&A`

### AT-2391: GAC: New GenAI concept batching-and-continuous-batching: core docs

- id: AT-2391
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2391-gac-new-genai-concept-batching-and-continuous-batc`
- allowed files: `06-genai-systems/00-concepts/batching-and-continuous-batching/README.md`; `06-genai-systems/00-concepts/batching-and-continuous-batching/THEORY.md`
- goal: Create the folder with README.md, THEORY.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept batching-and-continuous-batching: core docs`

### AT-2392: GAC: New GenAI concept batching-and-continuous-batching: diagrams

- id: AT-2392
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, AT-2391
- branch: `agent-task/at-2392-gac-new-genai-concept-batching-and-continuous-batc`
- allowed files: `06-genai-systems/00-concepts/batching-and-continuous-batching/diagrams/*.mmd`; `06-genai-systems/00-concepts/batching-and-continuous-batching/THEORY.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept batching-and-continuous-batching: diagrams`

### AT-2393: GAC: New GenAI concept batching-and-continuous-batching: interview Q&A

- id: AT-2393
- status: PLANNED
- type: docs | wave: W6 | size: M
- depends_on: AT-1787, AT-2392
- branch: `agent-task/at-2393-gac-new-genai-concept-batching-and-continuous-batc`
- allowed files: `06-genai-systems/00-concepts/batching-and-continuous-batching/INTERVIEW-QA.md`
- goal: At least 12 questions with model answers and follow-ups.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept batching-and-continuous-batching: interview Q&A`

### AT-2394: GAC: New GenAI concept prefix-caching-and-paged-attention: core docs

- id: AT-2394
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2394-gac-new-genai-concept-prefix-caching-and-paged-att`
- allowed files: `06-genai-systems/00-concepts/prefix-caching-and-paged-attention/README.md`; `06-genai-systems/00-concepts/prefix-caching-and-paged-attention/THEORY.md`
- goal: Create the folder with README.md, THEORY.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept prefix-caching-and-paged-attention: core docs`

### AT-2395: GAC: New GenAI concept prefix-caching-and-paged-attention: diagrams

- id: AT-2395
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, AT-2394
- branch: `agent-task/at-2395-gac-new-genai-concept-prefix-caching-and-paged-att`
- allowed files: `06-genai-systems/00-concepts/prefix-caching-and-paged-attention/diagrams/*.mmd`; `06-genai-systems/00-concepts/prefix-caching-and-paged-attention/THEORY.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept prefix-caching-and-paged-attention: diagrams`

### AT-2396: GAC: New GenAI concept prefix-caching-and-paged-attention: interview Q&A

- id: AT-2396
- status: PLANNED
- type: docs | wave: W6 | size: M
- depends_on: AT-1787, AT-2395
- branch: `agent-task/at-2396-gac-new-genai-concept-prefix-caching-and-paged-att`
- allowed files: `06-genai-systems/00-concepts/prefix-caching-and-paged-attention/INTERVIEW-QA.md`
- goal: At least 12 questions with model answers and follow-ups.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept prefix-caching-and-paged-attention: interview Q&A`

### AT-2397: GAC: New GenAI concept human-in-the-loop-workflows: core docs

- id: AT-2397
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2397-gac-new-genai-concept-human-in-the-loop-workflows`
- allowed files: `06-genai-systems/00-concepts/human-in-the-loop-workflows/README.md`; `06-genai-systems/00-concepts/human-in-the-loop-workflows/THEORY.md`
- goal: Create the folder with README.md, THEORY.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept human-in-the-loop-workflows: core docs`

### AT-2398: GAC: New GenAI concept human-in-the-loop-workflows: diagrams

- id: AT-2398
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, AT-2397
- branch: `agent-task/at-2398-gac-new-genai-concept-human-in-the-loop-workflows`
- allowed files: `06-genai-systems/00-concepts/human-in-the-loop-workflows/diagrams/*.mmd`; `06-genai-systems/00-concepts/human-in-the-loop-workflows/THEORY.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept human-in-the-loop-workflows: diagrams`

### AT-2399: GAC: New GenAI concept human-in-the-loop-workflows: interview Q&A

- id: AT-2399
- status: PLANNED
- type: docs | wave: W6 | size: M
- depends_on: AT-1787, AT-2398
- branch: `agent-task/at-2399-gac-new-genai-concept-human-in-the-loop-workflows`
- allowed files: `06-genai-systems/00-concepts/human-in-the-loop-workflows/INTERVIEW-QA.md`
- goal: At least 12 questions with model answers and follow-ups.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI concept human-in-the-loop-workflows: interview Q&A`
