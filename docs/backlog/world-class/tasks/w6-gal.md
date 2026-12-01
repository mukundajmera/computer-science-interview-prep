# W6: New topics (gal)

48 tasks, first ID AT-2400, last ID AT-2447 (checkpoints may be interleaved). Global rules and the PR template are in [../README.md](../README.md). Each task is one branch, one commit and one PR; touch only the listed files.

### AT-2400: GAL: New GenAI LLD project prompt-template-registry: core docs

- id: AT-2400
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2400-gal-new-genai-lld-project-prompt-template-registry`
- allowed files: `06-genai-systems/01-llm-lld-projects/prompt-template-registry/PROBLEM.md`; `06-genai-systems/01-llm-lld-projects/prompt-template-registry/APPROACH.md`; `06-genai-systems/01-llm-lld-projects/prompt-template-registry/DESIGN.md`
- goal: Create the folder with PROBLEM.md, APPROACH.md, DESIGN.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI LLD project prompt-template-registry: core docs`

### AT-2401: GAL: New GenAI LLD project prompt-template-registry: remaining docs

- id: AT-2401
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-1787, AT-2400
- branch: `agent-task/at-2401-gal-new-genai-lld-project-prompt-template-registry`
- allowed files: `06-genai-systems/01-llm-lld-projects/prompt-template-registry/PITFALLS.md`; `06-genai-systems/01-llm-lld-projects/prompt-template-registry/FOLLOW-UPS.md`; `06-genai-systems/01-llm-lld-projects/prompt-template-registry/RUBRIC.md`
- goal: Write PITFALLS.md, FOLLOW-UPS.md, RUBRIC.md.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI LLD project prompt-template-registry: remaining docs`

### AT-2402: GAL: New GenAI LLD project prompt-template-registry: diagrams

- id: AT-2402
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, all AT-2400..AT-2401
- branch: `agent-task/at-2402-gal-new-genai-lld-project-prompt-template-registry`
- allowed files: `06-genai-systems/01-llm-lld-projects/prompt-template-registry/diagrams/*.mmd`; `06-genai-systems/01-llm-lld-projects/prompt-template-registry/DESIGN.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI LLD project prompt-template-registry: diagrams`

### AT-2403: GAL: New GenAI LLD project prompt-template-registry: Python v1-basic with tests

- id: AT-2403
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-2400..AT-2402
- branch: `agent-task/at-2403-gal-new-genai-lld-project-prompt-template-registry`
- allowed files: `06-genai-systems/01-llm-lld-projects/prompt-template-registry/python/v1-basic/`; `06-genai-systems/01-llm-lld-projects/prompt-template-registry/python/tests/`
- goal: Minimal correct implementation plus tests.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/01-llm-lld-projects/prompt-template-registry/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New GenAI LLD project prompt-template-registry: Python v1-basic with t`

### AT-2404: GAL: New GenAI LLD project prompt-template-registry: Python v2-extended

- id: AT-2404
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-2400..AT-2403
- branch: `agent-task/at-2404-gal-new-genai-lld-project-prompt-template-registry`
- allowed files: `06-genai-systems/01-llm-lld-projects/prompt-template-registry/python/v2-extended/`; `06-genai-systems/01-llm-lld-projects/prompt-template-registry/python/tests/`
- goal: Concurrency, limits and failure handling named in PITFALLS.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/01-llm-lld-projects/prompt-template-registry/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New GenAI LLD project prompt-template-registry: Python v2-extended`

### AT-2405: GAL: New GenAI LLD project prompt-template-registry: Python v3-optimized

- id: AT-2405
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-2400..AT-2404
- branch: `agent-task/at-2405-gal-new-genai-lld-project-prompt-template-registry`
- allowed files: `06-genai-systems/01-llm-lld-projects/prompt-template-registry/python/v3-optimized/`; `06-genai-systems/01-llm-lld-projects/prompt-template-registry/python/tests/`
- goal: Optimized structure with a measured micro-benchmark in the test file.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/01-llm-lld-projects/prompt-template-registry/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New GenAI LLD project prompt-template-registry: Python v3-optimized`

### AT-2406: GAL: New GenAI LLD project llm-response-cache: core docs

- id: AT-2406
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2406-gal-new-genai-lld-project-llm-response-cache-core`
- allowed files: `06-genai-systems/01-llm-lld-projects/llm-response-cache/PROBLEM.md`; `06-genai-systems/01-llm-lld-projects/llm-response-cache/APPROACH.md`; `06-genai-systems/01-llm-lld-projects/llm-response-cache/DESIGN.md`
- goal: Create the folder with PROBLEM.md, APPROACH.md, DESIGN.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI LLD project llm-response-cache: core docs`

### AT-2407: GAL: New GenAI LLD project llm-response-cache: remaining docs

- id: AT-2407
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-1787, AT-2406
- branch: `agent-task/at-2407-gal-new-genai-lld-project-llm-response-cache-remai`
- allowed files: `06-genai-systems/01-llm-lld-projects/llm-response-cache/PITFALLS.md`; `06-genai-systems/01-llm-lld-projects/llm-response-cache/FOLLOW-UPS.md`; `06-genai-systems/01-llm-lld-projects/llm-response-cache/RUBRIC.md`
- goal: Write PITFALLS.md, FOLLOW-UPS.md, RUBRIC.md.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI LLD project llm-response-cache: remaining docs`

### AT-2408: GAL: New GenAI LLD project llm-response-cache: diagrams

- id: AT-2408
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, all AT-2406..AT-2407
- branch: `agent-task/at-2408-gal-new-genai-lld-project-llm-response-cache-diagr`
- allowed files: `06-genai-systems/01-llm-lld-projects/llm-response-cache/diagrams/*.mmd`; `06-genai-systems/01-llm-lld-projects/llm-response-cache/DESIGN.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI LLD project llm-response-cache: diagrams`

### AT-2409: GAL: New GenAI LLD project llm-response-cache: Python v1-basic with tests

- id: AT-2409
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-2406..AT-2408
- branch: `agent-task/at-2409-gal-new-genai-lld-project-llm-response-cache-pytho`
- allowed files: `06-genai-systems/01-llm-lld-projects/llm-response-cache/python/v1-basic/`; `06-genai-systems/01-llm-lld-projects/llm-response-cache/python/tests/`
- goal: Minimal correct implementation plus tests.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/01-llm-lld-projects/llm-response-cache/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New GenAI LLD project llm-response-cache: Python v1-basic with tests`

### AT-2410: GAL: New GenAI LLD project llm-response-cache: Python v2-extended

- id: AT-2410
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-2406..AT-2409
- branch: `agent-task/at-2410-gal-new-genai-lld-project-llm-response-cache-pytho`
- allowed files: `06-genai-systems/01-llm-lld-projects/llm-response-cache/python/v2-extended/`; `06-genai-systems/01-llm-lld-projects/llm-response-cache/python/tests/`
- goal: Concurrency, limits and failure handling named in PITFALLS.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/01-llm-lld-projects/llm-response-cache/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New GenAI LLD project llm-response-cache: Python v2-extended`

### AT-2411: GAL: New GenAI LLD project llm-response-cache: Python v3-optimized

- id: AT-2411
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-2406..AT-2410
- branch: `agent-task/at-2411-gal-new-genai-lld-project-llm-response-cache-pytho`
- allowed files: `06-genai-systems/01-llm-lld-projects/llm-response-cache/python/v3-optimized/`; `06-genai-systems/01-llm-lld-projects/llm-response-cache/python/tests/`
- goal: Optimized structure with a measured micro-benchmark in the test file.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/01-llm-lld-projects/llm-response-cache/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New GenAI LLD project llm-response-cache: Python v3-optimized`

### AT-2412: GAL: New GenAI LLD project agent-state-machine: core docs

- id: AT-2412
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2412-gal-new-genai-lld-project-agent-state-machine-core`
- allowed files: `06-genai-systems/01-llm-lld-projects/agent-state-machine/PROBLEM.md`; `06-genai-systems/01-llm-lld-projects/agent-state-machine/APPROACH.md`; `06-genai-systems/01-llm-lld-projects/agent-state-machine/DESIGN.md`
- goal: Create the folder with PROBLEM.md, APPROACH.md, DESIGN.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI LLD project agent-state-machine: core docs`

### AT-2413: GAL: New GenAI LLD project agent-state-machine: remaining docs

- id: AT-2413
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-1787, AT-2412
- branch: `agent-task/at-2413-gal-new-genai-lld-project-agent-state-machine-rema`
- allowed files: `06-genai-systems/01-llm-lld-projects/agent-state-machine/PITFALLS.md`; `06-genai-systems/01-llm-lld-projects/agent-state-machine/FOLLOW-UPS.md`; `06-genai-systems/01-llm-lld-projects/agent-state-machine/RUBRIC.md`
- goal: Write PITFALLS.md, FOLLOW-UPS.md, RUBRIC.md.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI LLD project agent-state-machine: remaining docs`

### AT-2414: GAL: New GenAI LLD project agent-state-machine: diagrams

- id: AT-2414
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, all AT-2412..AT-2413
- branch: `agent-task/at-2414-gal-new-genai-lld-project-agent-state-machine-diag`
- allowed files: `06-genai-systems/01-llm-lld-projects/agent-state-machine/diagrams/*.mmd`; `06-genai-systems/01-llm-lld-projects/agent-state-machine/DESIGN.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI LLD project agent-state-machine: diagrams`

### AT-2415: GAL: New GenAI LLD project agent-state-machine: Python v1-basic with tests

- id: AT-2415
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-2412..AT-2414
- branch: `agent-task/at-2415-gal-new-genai-lld-project-agent-state-machine-pyth`
- allowed files: `06-genai-systems/01-llm-lld-projects/agent-state-machine/python/v1-basic/`; `06-genai-systems/01-llm-lld-projects/agent-state-machine/python/tests/`
- goal: Minimal correct implementation plus tests.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/01-llm-lld-projects/agent-state-machine/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New GenAI LLD project agent-state-machine: Python v1-basic with tests`

### AT-2416: GAL: New GenAI LLD project agent-state-machine: Python v2-extended

- id: AT-2416
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-2412..AT-2415
- branch: `agent-task/at-2416-gal-new-genai-lld-project-agent-state-machine-pyth`
- allowed files: `06-genai-systems/01-llm-lld-projects/agent-state-machine/python/v2-extended/`; `06-genai-systems/01-llm-lld-projects/agent-state-machine/python/tests/`
- goal: Concurrency, limits and failure handling named in PITFALLS.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/01-llm-lld-projects/agent-state-machine/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New GenAI LLD project agent-state-machine: Python v2-extended`

### AT-2417: GAL: New GenAI LLD project agent-state-machine: Python v3-optimized

- id: AT-2417
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-2412..AT-2416
- branch: `agent-task/at-2417-gal-new-genai-lld-project-agent-state-machine-pyth`
- allowed files: `06-genai-systems/01-llm-lld-projects/agent-state-machine/python/v3-optimized/`; `06-genai-systems/01-llm-lld-projects/agent-state-machine/python/tests/`
- goal: Optimized structure with a measured micro-benchmark in the test file.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/01-llm-lld-projects/agent-state-machine/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New GenAI LLD project agent-state-machine: Python v3-optimized`

### AT-2418: GAL: New GenAI LLD project tool-call-validator: core docs

- id: AT-2418
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2418-gal-new-genai-lld-project-tool-call-validator-core`
- allowed files: `06-genai-systems/01-llm-lld-projects/tool-call-validator/PROBLEM.md`; `06-genai-systems/01-llm-lld-projects/tool-call-validator/APPROACH.md`; `06-genai-systems/01-llm-lld-projects/tool-call-validator/DESIGN.md`
- goal: Create the folder with PROBLEM.md, APPROACH.md, DESIGN.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI LLD project tool-call-validator: core docs`

### AT-2419: GAL: New GenAI LLD project tool-call-validator: remaining docs

- id: AT-2419
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-1787, AT-2418
- branch: `agent-task/at-2419-gal-new-genai-lld-project-tool-call-validator-rema`
- allowed files: `06-genai-systems/01-llm-lld-projects/tool-call-validator/PITFALLS.md`; `06-genai-systems/01-llm-lld-projects/tool-call-validator/FOLLOW-UPS.md`; `06-genai-systems/01-llm-lld-projects/tool-call-validator/RUBRIC.md`
- goal: Write PITFALLS.md, FOLLOW-UPS.md, RUBRIC.md.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI LLD project tool-call-validator: remaining docs`

### AT-2420: GAL: New GenAI LLD project tool-call-validator: diagrams

- id: AT-2420
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, all AT-2418..AT-2419
- branch: `agent-task/at-2420-gal-new-genai-lld-project-tool-call-validator-diag`
- allowed files: `06-genai-systems/01-llm-lld-projects/tool-call-validator/diagrams/*.mmd`; `06-genai-systems/01-llm-lld-projects/tool-call-validator/DESIGN.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI LLD project tool-call-validator: diagrams`

### AT-2421: GAL: New GenAI LLD project tool-call-validator: Python v1-basic with tests

- id: AT-2421
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-2418..AT-2420
- branch: `agent-task/at-2421-gal-new-genai-lld-project-tool-call-validator-pyth`
- allowed files: `06-genai-systems/01-llm-lld-projects/tool-call-validator/python/v1-basic/`; `06-genai-systems/01-llm-lld-projects/tool-call-validator/python/tests/`
- goal: Minimal correct implementation plus tests.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/01-llm-lld-projects/tool-call-validator/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New GenAI LLD project tool-call-validator: Python v1-basic with tests`

### AT-2422: GAL: New GenAI LLD project tool-call-validator: Python v2-extended

- id: AT-2422
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-2418..AT-2421
- branch: `agent-task/at-2422-gal-new-genai-lld-project-tool-call-validator-pyth`
- allowed files: `06-genai-systems/01-llm-lld-projects/tool-call-validator/python/v2-extended/`; `06-genai-systems/01-llm-lld-projects/tool-call-validator/python/tests/`
- goal: Concurrency, limits and failure handling named in PITFALLS.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/01-llm-lld-projects/tool-call-validator/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New GenAI LLD project tool-call-validator: Python v2-extended`

### AT-2423: GAL: New GenAI LLD project tool-call-validator: Python v3-optimized

- id: AT-2423
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-2418..AT-2422
- branch: `agent-task/at-2423-gal-new-genai-lld-project-tool-call-validator-pyth`
- allowed files: `06-genai-systems/01-llm-lld-projects/tool-call-validator/python/v3-optimized/`; `06-genai-systems/01-llm-lld-projects/tool-call-validator/python/tests/`
- goal: Optimized structure with a measured micro-benchmark in the test file.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/01-llm-lld-projects/tool-call-validator/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New GenAI LLD project tool-call-validator: Python v3-optimized`

### AT-2424: GAL: New GenAI LLD project rag-citation-verifier: core docs

- id: AT-2424
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2424-gal-new-genai-lld-project-rag-citation-verifier-co`
- allowed files: `06-genai-systems/01-llm-lld-projects/rag-citation-verifier/PROBLEM.md`; `06-genai-systems/01-llm-lld-projects/rag-citation-verifier/APPROACH.md`; `06-genai-systems/01-llm-lld-projects/rag-citation-verifier/DESIGN.md`
- goal: Create the folder with PROBLEM.md, APPROACH.md, DESIGN.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI LLD project rag-citation-verifier: core docs`

### AT-2425: GAL: New GenAI LLD project rag-citation-verifier: remaining docs

- id: AT-2425
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-1787, AT-2424
- branch: `agent-task/at-2425-gal-new-genai-lld-project-rag-citation-verifier-re`
- allowed files: `06-genai-systems/01-llm-lld-projects/rag-citation-verifier/PITFALLS.md`; `06-genai-systems/01-llm-lld-projects/rag-citation-verifier/FOLLOW-UPS.md`; `06-genai-systems/01-llm-lld-projects/rag-citation-verifier/RUBRIC.md`
- goal: Write PITFALLS.md, FOLLOW-UPS.md, RUBRIC.md.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI LLD project rag-citation-verifier: remaining docs`

### AT-2426: GAL: New GenAI LLD project rag-citation-verifier: diagrams

- id: AT-2426
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, all AT-2424..AT-2425
- branch: `agent-task/at-2426-gal-new-genai-lld-project-rag-citation-verifier-di`
- allowed files: `06-genai-systems/01-llm-lld-projects/rag-citation-verifier/diagrams/*.mmd`; `06-genai-systems/01-llm-lld-projects/rag-citation-verifier/DESIGN.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI LLD project rag-citation-verifier: diagrams`

### AT-2427: GAL: New GenAI LLD project rag-citation-verifier: Python v1-basic with tests

- id: AT-2427
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-2424..AT-2426
- branch: `agent-task/at-2427-gal-new-genai-lld-project-rag-citation-verifier-py`
- allowed files: `06-genai-systems/01-llm-lld-projects/rag-citation-verifier/python/v1-basic/`; `06-genai-systems/01-llm-lld-projects/rag-citation-verifier/python/tests/`
- goal: Minimal correct implementation plus tests.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/01-llm-lld-projects/rag-citation-verifier/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New GenAI LLD project rag-citation-verifier: Python v1-basic with test`

### AT-2428: GAL: New GenAI LLD project rag-citation-verifier: Python v2-extended

- id: AT-2428
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-2424..AT-2427
- branch: `agent-task/at-2428-gal-new-genai-lld-project-rag-citation-verifier-py`
- allowed files: `06-genai-systems/01-llm-lld-projects/rag-citation-verifier/python/v2-extended/`; `06-genai-systems/01-llm-lld-projects/rag-citation-verifier/python/tests/`
- goal: Concurrency, limits and failure handling named in PITFALLS.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/01-llm-lld-projects/rag-citation-verifier/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New GenAI LLD project rag-citation-verifier: Python v2-extended`

### AT-2429: GAL: New GenAI LLD project rag-citation-verifier: Python v3-optimized

- id: AT-2429
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-2424..AT-2428
- branch: `agent-task/at-2429-gal-new-genai-lld-project-rag-citation-verifier-py`
- allowed files: `06-genai-systems/01-llm-lld-projects/rag-citation-verifier/python/v3-optimized/`; `06-genai-systems/01-llm-lld-projects/rag-citation-verifier/python/tests/`
- goal: Optimized structure with a measured micro-benchmark in the test file.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/01-llm-lld-projects/rag-citation-verifier/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New GenAI LLD project rag-citation-verifier: Python v3-optimized`

### AT-2430: GAL: New GenAI LLD project token-budget-enforcer: core docs

- id: AT-2430
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2430-gal-new-genai-lld-project-token-budget-enforcer-co`
- allowed files: `06-genai-systems/01-llm-lld-projects/token-budget-enforcer/PROBLEM.md`; `06-genai-systems/01-llm-lld-projects/token-budget-enforcer/APPROACH.md`; `06-genai-systems/01-llm-lld-projects/token-budget-enforcer/DESIGN.md`
- goal: Create the folder with PROBLEM.md, APPROACH.md, DESIGN.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI LLD project token-budget-enforcer: core docs`

### AT-2431: GAL: New GenAI LLD project token-budget-enforcer: remaining docs

- id: AT-2431
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-1787, AT-2430
- branch: `agent-task/at-2431-gal-new-genai-lld-project-token-budget-enforcer-re`
- allowed files: `06-genai-systems/01-llm-lld-projects/token-budget-enforcer/PITFALLS.md`; `06-genai-systems/01-llm-lld-projects/token-budget-enforcer/FOLLOW-UPS.md`; `06-genai-systems/01-llm-lld-projects/token-budget-enforcer/RUBRIC.md`
- goal: Write PITFALLS.md, FOLLOW-UPS.md, RUBRIC.md.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI LLD project token-budget-enforcer: remaining docs`

### AT-2432: GAL: New GenAI LLD project token-budget-enforcer: diagrams

- id: AT-2432
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, all AT-2430..AT-2431
- branch: `agent-task/at-2432-gal-new-genai-lld-project-token-budget-enforcer-di`
- allowed files: `06-genai-systems/01-llm-lld-projects/token-budget-enforcer/diagrams/*.mmd`; `06-genai-systems/01-llm-lld-projects/token-budget-enforcer/DESIGN.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI LLD project token-budget-enforcer: diagrams`

### AT-2433: GAL: New GenAI LLD project token-budget-enforcer: Python v1-basic with tests

- id: AT-2433
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-2430..AT-2432
- branch: `agent-task/at-2433-gal-new-genai-lld-project-token-budget-enforcer-py`
- allowed files: `06-genai-systems/01-llm-lld-projects/token-budget-enforcer/python/v1-basic/`; `06-genai-systems/01-llm-lld-projects/token-budget-enforcer/python/tests/`
- goal: Minimal correct implementation plus tests.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/01-llm-lld-projects/token-budget-enforcer/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New GenAI LLD project token-budget-enforcer: Python v1-basic with test`

### AT-2434: GAL: New GenAI LLD project token-budget-enforcer: Python v2-extended

- id: AT-2434
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-2430..AT-2433
- branch: `agent-task/at-2434-gal-new-genai-lld-project-token-budget-enforcer-py`
- allowed files: `06-genai-systems/01-llm-lld-projects/token-budget-enforcer/python/v2-extended/`; `06-genai-systems/01-llm-lld-projects/token-budget-enforcer/python/tests/`
- goal: Concurrency, limits and failure handling named in PITFALLS.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/01-llm-lld-projects/token-budget-enforcer/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New GenAI LLD project token-budget-enforcer: Python v2-extended`

### AT-2435: GAL: New GenAI LLD project token-budget-enforcer: Python v3-optimized

- id: AT-2435
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-2430..AT-2434
- branch: `agent-task/at-2435-gal-new-genai-lld-project-token-budget-enforcer-py`
- allowed files: `06-genai-systems/01-llm-lld-projects/token-budget-enforcer/python/v3-optimized/`; `06-genai-systems/01-llm-lld-projects/token-budget-enforcer/python/tests/`
- goal: Optimized structure with a measured micro-benchmark in the test file.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/01-llm-lld-projects/token-budget-enforcer/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New GenAI LLD project token-budget-enforcer: Python v3-optimized`

### AT-2436: GAL: New GenAI LLD project llm-retry-and-fallback-router: core docs

- id: AT-2436
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2436-gal-new-genai-lld-project-llm-retry-and-fallback-r`
- allowed files: `06-genai-systems/01-llm-lld-projects/llm-retry-and-fallback-router/PROBLEM.md`; `06-genai-systems/01-llm-lld-projects/llm-retry-and-fallback-router/APPROACH.md`; `06-genai-systems/01-llm-lld-projects/llm-retry-and-fallback-router/DESIGN.md`
- goal: Create the folder with PROBLEM.md, APPROACH.md, DESIGN.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI LLD project llm-retry-and-fallback-router: core docs`

### AT-2437: GAL: New GenAI LLD project llm-retry-and-fallback-router: remaining docs

- id: AT-2437
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-1787, AT-2436
- branch: `agent-task/at-2437-gal-new-genai-lld-project-llm-retry-and-fallback-r`
- allowed files: `06-genai-systems/01-llm-lld-projects/llm-retry-and-fallback-router/PITFALLS.md`; `06-genai-systems/01-llm-lld-projects/llm-retry-and-fallback-router/FOLLOW-UPS.md`; `06-genai-systems/01-llm-lld-projects/llm-retry-and-fallback-router/RUBRIC.md`
- goal: Write PITFALLS.md, FOLLOW-UPS.md, RUBRIC.md.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI LLD project llm-retry-and-fallback-router: remaining docs`

### AT-2438: GAL: New GenAI LLD project llm-retry-and-fallback-router: diagrams

- id: AT-2438
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, all AT-2436..AT-2437
- branch: `agent-task/at-2438-gal-new-genai-lld-project-llm-retry-and-fallback-r`
- allowed files: `06-genai-systems/01-llm-lld-projects/llm-retry-and-fallback-router/diagrams/*.mmd`; `06-genai-systems/01-llm-lld-projects/llm-retry-and-fallback-router/DESIGN.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI LLD project llm-retry-and-fallback-router: diagrams`

### AT-2439: GAL: New GenAI LLD project llm-retry-and-fallback-router: Python v1-basic with tests

- id: AT-2439
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-2436..AT-2438
- branch: `agent-task/at-2439-gal-new-genai-lld-project-llm-retry-and-fallback-r`
- allowed files: `06-genai-systems/01-llm-lld-projects/llm-retry-and-fallback-router/python/v1-basic/`; `06-genai-systems/01-llm-lld-projects/llm-retry-and-fallback-router/python/tests/`
- goal: Minimal correct implementation plus tests.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/01-llm-lld-projects/llm-retry-and-fallback-router/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New GenAI LLD project llm-retry-and-fallback-router: Python v1-basic w`

### AT-2440: GAL: New GenAI LLD project llm-retry-and-fallback-router: Python v2-extended

- id: AT-2440
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-2436..AT-2439
- branch: `agent-task/at-2440-gal-new-genai-lld-project-llm-retry-and-fallback-r`
- allowed files: `06-genai-systems/01-llm-lld-projects/llm-retry-and-fallback-router/python/v2-extended/`; `06-genai-systems/01-llm-lld-projects/llm-retry-and-fallback-router/python/tests/`
- goal: Concurrency, limits and failure handling named in PITFALLS.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/01-llm-lld-projects/llm-retry-and-fallback-router/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New GenAI LLD project llm-retry-and-fallback-router: Python v2-extende`

### AT-2441: GAL: New GenAI LLD project llm-retry-and-fallback-router: Python v3-optimized

- id: AT-2441
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-2436..AT-2440
- branch: `agent-task/at-2441-gal-new-genai-lld-project-llm-retry-and-fallback-r`
- allowed files: `06-genai-systems/01-llm-lld-projects/llm-retry-and-fallback-router/python/v3-optimized/`; `06-genai-systems/01-llm-lld-projects/llm-retry-and-fallback-router/python/tests/`
- goal: Optimized structure with a measured micro-benchmark in the test file.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/01-llm-lld-projects/llm-retry-and-fallback-router/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New GenAI LLD project llm-retry-and-fallback-router: Python v3-optimiz`

### AT-2442: GAL: New GenAI LLD project eval-dataset-manager: core docs

- id: AT-2442
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2442-gal-new-genai-lld-project-eval-dataset-manager-cor`
- allowed files: `06-genai-systems/01-llm-lld-projects/eval-dataset-manager/PROBLEM.md`; `06-genai-systems/01-llm-lld-projects/eval-dataset-manager/APPROACH.md`; `06-genai-systems/01-llm-lld-projects/eval-dataset-manager/DESIGN.md`
- goal: Create the folder with PROBLEM.md, APPROACH.md, DESIGN.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI LLD project eval-dataset-manager: core docs`

### AT-2443: GAL: New GenAI LLD project eval-dataset-manager: remaining docs

- id: AT-2443
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-1787, AT-2442
- branch: `agent-task/at-2443-gal-new-genai-lld-project-eval-dataset-manager-rem`
- allowed files: `06-genai-systems/01-llm-lld-projects/eval-dataset-manager/PITFALLS.md`; `06-genai-systems/01-llm-lld-projects/eval-dataset-manager/FOLLOW-UPS.md`; `06-genai-systems/01-llm-lld-projects/eval-dataset-manager/RUBRIC.md`
- goal: Write PITFALLS.md, FOLLOW-UPS.md, RUBRIC.md.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI LLD project eval-dataset-manager: remaining docs`

### AT-2444: GAL: New GenAI LLD project eval-dataset-manager: diagrams

- id: AT-2444
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, all AT-2442..AT-2443
- branch: `agent-task/at-2444-gal-new-genai-lld-project-eval-dataset-manager-dia`
- allowed files: `06-genai-systems/01-llm-lld-projects/eval-dataset-manager/diagrams/*.mmd`; `06-genai-systems/01-llm-lld-projects/eval-dataset-manager/DESIGN.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI LLD project eval-dataset-manager: diagrams`

### AT-2445: GAL: New GenAI LLD project eval-dataset-manager: Python v1-basic with tests

- id: AT-2445
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-2442..AT-2444
- branch: `agent-task/at-2445-gal-new-genai-lld-project-eval-dataset-manager-pyt`
- allowed files: `06-genai-systems/01-llm-lld-projects/eval-dataset-manager/python/v1-basic/`; `06-genai-systems/01-llm-lld-projects/eval-dataset-manager/python/tests/`
- goal: Minimal correct implementation plus tests.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/01-llm-lld-projects/eval-dataset-manager/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New GenAI LLD project eval-dataset-manager: Python v1-basic with tests`

### AT-2446: GAL: New GenAI LLD project eval-dataset-manager: Python v2-extended

- id: AT-2446
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-2442..AT-2445
- branch: `agent-task/at-2446-gal-new-genai-lld-project-eval-dataset-manager-pyt`
- allowed files: `06-genai-systems/01-llm-lld-projects/eval-dataset-manager/python/v2-extended/`; `06-genai-systems/01-llm-lld-projects/eval-dataset-manager/python/tests/`
- goal: Concurrency, limits and failure handling named in PITFALLS.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/01-llm-lld-projects/eval-dataset-manager/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New GenAI LLD project eval-dataset-manager: Python v2-extended`

### AT-2447: GAL: New GenAI LLD project eval-dataset-manager: Python v3-optimized

- id: AT-2447
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-2442..AT-2446
- branch: `agent-task/at-2447-gal-new-genai-lld-project-eval-dataset-manager-pyt`
- allowed files: `06-genai-systems/01-llm-lld-projects/eval-dataset-manager/python/v3-optimized/`; `06-genai-systems/01-llm-lld-projects/eval-dataset-manager/python/tests/`
- goal: Optimized structure with a measured micro-benchmark in the test file.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/01-llm-lld-projects/eval-dataset-manager/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New GenAI LLD project eval-dataset-manager: Python v3-optimized`
