# W6: New topics (gah)

36 tasks, first ID AT-2448, last ID AT-2483 (checkpoints may be interleaved). Global rules and the PR template are in [../README.md](../README.md). Each task is one branch, one commit and one PR; touch only the listed files.

### AT-2448: GAH: New GenAI HLD project customer-support-agent-platform: core docs

- id: AT-2448
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2448-gah-new-genai-hld-project-customer-support-agent-p`
- allowed files: `06-genai-systems/02-llm-hld-projects/customer-support-agent-platform/PROBLEM.md`; `06-genai-systems/02-llm-hld-projects/customer-support-agent-platform/APPROACH.md`; `06-genai-systems/02-llm-hld-projects/customer-support-agent-platform/DESIGN.md`
- goal: Create the folder with PROBLEM.md, APPROACH.md, DESIGN.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI HLD project customer-support-agent-platform: core docs`

### AT-2449: GAH: New GenAI HLD project customer-support-agent-platform: remaining docs

- id: AT-2449
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-1787, AT-2448
- branch: `agent-task/at-2449-gah-new-genai-hld-project-customer-support-agent-p`
- allowed files: `06-genai-systems/02-llm-hld-projects/customer-support-agent-platform/PITFALLS.md`; `06-genai-systems/02-llm-hld-projects/customer-support-agent-platform/COMPARISON.md`; `06-genai-systems/02-llm-hld-projects/customer-support-agent-platform/RUBRIC.md`; `06-genai-systems/02-llm-hld-projects/customer-support-agent-platform/FOLLOW-UPS.md`
- goal: Write PITFALLS.md, COMPARISON.md, RUBRIC.md, FOLLOW-UPS.md.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI HLD project customer-support-agent-platform: remaining docs`

### AT-2450: GAH: New GenAI HLD project customer-support-agent-platform: diagrams

- id: AT-2450
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, all AT-2448..AT-2449
- branch: `agent-task/at-2450-gah-new-genai-hld-project-customer-support-agent-p`
- allowed files: `06-genai-systems/02-llm-hld-projects/customer-support-agent-platform/diagrams/*.mmd`; `06-genai-systems/02-llm-hld-projects/customer-support-agent-platform/DESIGN.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI HLD project customer-support-agent-platform: diagrams`

### AT-2451: GAH: New GenAI HLD project customer-support-agent-platform: Python v1-basic with tests

- id: AT-2451
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-2448..AT-2450
- branch: `agent-task/at-2451-gah-new-genai-hld-project-customer-support-agent-p`
- allowed files: `06-genai-systems/02-llm-hld-projects/customer-support-agent-platform/python/v1-basic/`; `06-genai-systems/02-llm-hld-projects/customer-support-agent-platform/python/tests/`
- goal: Minimal correct implementation plus tests.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/02-llm-hld-projects/customer-support-agent-platform/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New GenAI HLD project customer-support-agent-platform: Python v1-basic`

### AT-2452: GAH: New GenAI HLD project customer-support-agent-platform: Python v2-extended

- id: AT-2452
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-2448..AT-2451
- branch: `agent-task/at-2452-gah-new-genai-hld-project-customer-support-agent-p`
- allowed files: `06-genai-systems/02-llm-hld-projects/customer-support-agent-platform/python/v2-extended/`; `06-genai-systems/02-llm-hld-projects/customer-support-agent-platform/python/tests/`
- goal: Concurrency, limits and failure handling named in PITFALLS.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/02-llm-hld-projects/customer-support-agent-platform/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New GenAI HLD project customer-support-agent-platform: Python v2-exten`

### AT-2453: GAH: New GenAI HLD project customer-support-agent-platform: Python v3-optimized

- id: AT-2453
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-2448..AT-2452
- branch: `agent-task/at-2453-gah-new-genai-hld-project-customer-support-agent-p`
- allowed files: `06-genai-systems/02-llm-hld-projects/customer-support-agent-platform/python/v3-optimized/`; `06-genai-systems/02-llm-hld-projects/customer-support-agent-platform/python/tests/`
- goal: Optimized structure with a measured micro-benchmark in the test file.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/02-llm-hld-projects/customer-support-agent-platform/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New GenAI HLD project customer-support-agent-platform: Python v3-optim`

### AT-2454: GAH: New GenAI HLD project code-review-assistant: core docs

- id: AT-2454
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2454-gah-new-genai-hld-project-code-review-assistant-co`
- allowed files: `06-genai-systems/02-llm-hld-projects/code-review-assistant/PROBLEM.md`; `06-genai-systems/02-llm-hld-projects/code-review-assistant/APPROACH.md`; `06-genai-systems/02-llm-hld-projects/code-review-assistant/DESIGN.md`
- goal: Create the folder with PROBLEM.md, APPROACH.md, DESIGN.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI HLD project code-review-assistant: core docs`

### AT-2455: GAH: New GenAI HLD project code-review-assistant: remaining docs

- id: AT-2455
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-1787, AT-2454
- branch: `agent-task/at-2455-gah-new-genai-hld-project-code-review-assistant-re`
- allowed files: `06-genai-systems/02-llm-hld-projects/code-review-assistant/PITFALLS.md`; `06-genai-systems/02-llm-hld-projects/code-review-assistant/COMPARISON.md`; `06-genai-systems/02-llm-hld-projects/code-review-assistant/RUBRIC.md`; `06-genai-systems/02-llm-hld-projects/code-review-assistant/FOLLOW-UPS.md`
- goal: Write PITFALLS.md, COMPARISON.md, RUBRIC.md, FOLLOW-UPS.md.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI HLD project code-review-assistant: remaining docs`

### AT-2456: GAH: New GenAI HLD project code-review-assistant: diagrams

- id: AT-2456
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, all AT-2454..AT-2455
- branch: `agent-task/at-2456-gah-new-genai-hld-project-code-review-assistant-di`
- allowed files: `06-genai-systems/02-llm-hld-projects/code-review-assistant/diagrams/*.mmd`; `06-genai-systems/02-llm-hld-projects/code-review-assistant/DESIGN.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI HLD project code-review-assistant: diagrams`

### AT-2457: GAH: New GenAI HLD project code-review-assistant: Python v1-basic with tests

- id: AT-2457
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-2454..AT-2456
- branch: `agent-task/at-2457-gah-new-genai-hld-project-code-review-assistant-py`
- allowed files: `06-genai-systems/02-llm-hld-projects/code-review-assistant/python/v1-basic/`; `06-genai-systems/02-llm-hld-projects/code-review-assistant/python/tests/`
- goal: Minimal correct implementation plus tests.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/02-llm-hld-projects/code-review-assistant/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New GenAI HLD project code-review-assistant: Python v1-basic with test`

### AT-2458: GAH: New GenAI HLD project code-review-assistant: Python v2-extended

- id: AT-2458
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-2454..AT-2457
- branch: `agent-task/at-2458-gah-new-genai-hld-project-code-review-assistant-py`
- allowed files: `06-genai-systems/02-llm-hld-projects/code-review-assistant/python/v2-extended/`; `06-genai-systems/02-llm-hld-projects/code-review-assistant/python/tests/`
- goal: Concurrency, limits and failure handling named in PITFALLS.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/02-llm-hld-projects/code-review-assistant/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New GenAI HLD project code-review-assistant: Python v2-extended`

### AT-2459: GAH: New GenAI HLD project code-review-assistant: Python v3-optimized

- id: AT-2459
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-2454..AT-2458
- branch: `agent-task/at-2459-gah-new-genai-hld-project-code-review-assistant-py`
- allowed files: `06-genai-systems/02-llm-hld-projects/code-review-assistant/python/v3-optimized/`; `06-genai-systems/02-llm-hld-projects/code-review-assistant/python/tests/`
- goal: Optimized structure with a measured micro-benchmark in the test file.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/02-llm-hld-projects/code-review-assistant/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New GenAI HLD project code-review-assistant: Python v3-optimized`

### AT-2460: GAH: New GenAI HLD project enterprise-knowledge-graph-qa: core docs

- id: AT-2460
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2460-gah-new-genai-hld-project-enterprise-knowledge-gra`
- allowed files: `06-genai-systems/02-llm-hld-projects/enterprise-knowledge-graph-qa/PROBLEM.md`; `06-genai-systems/02-llm-hld-projects/enterprise-knowledge-graph-qa/APPROACH.md`; `06-genai-systems/02-llm-hld-projects/enterprise-knowledge-graph-qa/DESIGN.md`
- goal: Create the folder with PROBLEM.md, APPROACH.md, DESIGN.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI HLD project enterprise-knowledge-graph-qa: core docs`

### AT-2461: GAH: New GenAI HLD project enterprise-knowledge-graph-qa: remaining docs

- id: AT-2461
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-1787, AT-2460
- branch: `agent-task/at-2461-gah-new-genai-hld-project-enterprise-knowledge-gra`
- allowed files: `06-genai-systems/02-llm-hld-projects/enterprise-knowledge-graph-qa/PITFALLS.md`; `06-genai-systems/02-llm-hld-projects/enterprise-knowledge-graph-qa/COMPARISON.md`; `06-genai-systems/02-llm-hld-projects/enterprise-knowledge-graph-qa/RUBRIC.md`; `06-genai-systems/02-llm-hld-projects/enterprise-knowledge-graph-qa/FOLLOW-UPS.md`
- goal: Write PITFALLS.md, COMPARISON.md, RUBRIC.md, FOLLOW-UPS.md.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI HLD project enterprise-knowledge-graph-qa: remaining docs`

### AT-2462: GAH: New GenAI HLD project enterprise-knowledge-graph-qa: diagrams

- id: AT-2462
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, all AT-2460..AT-2461
- branch: `agent-task/at-2462-gah-new-genai-hld-project-enterprise-knowledge-gra`
- allowed files: `06-genai-systems/02-llm-hld-projects/enterprise-knowledge-graph-qa/diagrams/*.mmd`; `06-genai-systems/02-llm-hld-projects/enterprise-knowledge-graph-qa/DESIGN.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI HLD project enterprise-knowledge-graph-qa: diagrams`

### AT-2463: GAH: New GenAI HLD project enterprise-knowledge-graph-qa: Python v1-basic with tests

- id: AT-2463
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-2460..AT-2462
- branch: `agent-task/at-2463-gah-new-genai-hld-project-enterprise-knowledge-gra`
- allowed files: `06-genai-systems/02-llm-hld-projects/enterprise-knowledge-graph-qa/python/v1-basic/`; `06-genai-systems/02-llm-hld-projects/enterprise-knowledge-graph-qa/python/tests/`
- goal: Minimal correct implementation plus tests.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/02-llm-hld-projects/enterprise-knowledge-graph-qa/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New GenAI HLD project enterprise-knowledge-graph-qa: Python v1-basic w`

### AT-2464: GAH: New GenAI HLD project enterprise-knowledge-graph-qa: Python v2-extended

- id: AT-2464
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-2460..AT-2463
- branch: `agent-task/at-2464-gah-new-genai-hld-project-enterprise-knowledge-gra`
- allowed files: `06-genai-systems/02-llm-hld-projects/enterprise-knowledge-graph-qa/python/v2-extended/`; `06-genai-systems/02-llm-hld-projects/enterprise-knowledge-graph-qa/python/tests/`
- goal: Concurrency, limits and failure handling named in PITFALLS.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/02-llm-hld-projects/enterprise-knowledge-graph-qa/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New GenAI HLD project enterprise-knowledge-graph-qa: Python v2-extende`

### AT-2465: GAH: New GenAI HLD project enterprise-knowledge-graph-qa: Python v3-optimized

- id: AT-2465
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-2460..AT-2464
- branch: `agent-task/at-2465-gah-new-genai-hld-project-enterprise-knowledge-gra`
- allowed files: `06-genai-systems/02-llm-hld-projects/enterprise-knowledge-graph-qa/python/v3-optimized/`; `06-genai-systems/02-llm-hld-projects/enterprise-knowledge-graph-qa/python/tests/`
- goal: Optimized structure with a measured micro-benchmark in the test file.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/02-llm-hld-projects/enterprise-knowledge-graph-qa/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New GenAI HLD project enterprise-knowledge-graph-qa: Python v3-optimiz`

### AT-2466: GAH: New GenAI HLD project multimodal-document-processing: core docs

- id: AT-2466
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2466-gah-new-genai-hld-project-multimodal-document-proc`
- allowed files: `06-genai-systems/02-llm-hld-projects/multimodal-document-processing/PROBLEM.md`; `06-genai-systems/02-llm-hld-projects/multimodal-document-processing/APPROACH.md`; `06-genai-systems/02-llm-hld-projects/multimodal-document-processing/DESIGN.md`
- goal: Create the folder with PROBLEM.md, APPROACH.md, DESIGN.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI HLD project multimodal-document-processing: core docs`

### AT-2467: GAH: New GenAI HLD project multimodal-document-processing: remaining docs

- id: AT-2467
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-1787, AT-2466
- branch: `agent-task/at-2467-gah-new-genai-hld-project-multimodal-document-proc`
- allowed files: `06-genai-systems/02-llm-hld-projects/multimodal-document-processing/PITFALLS.md`; `06-genai-systems/02-llm-hld-projects/multimodal-document-processing/COMPARISON.md`; `06-genai-systems/02-llm-hld-projects/multimodal-document-processing/RUBRIC.md`; `06-genai-systems/02-llm-hld-projects/multimodal-document-processing/FOLLOW-UPS.md`
- goal: Write PITFALLS.md, COMPARISON.md, RUBRIC.md, FOLLOW-UPS.md.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI HLD project multimodal-document-processing: remaining docs`

### AT-2468: GAH: New GenAI HLD project multimodal-document-processing: diagrams

- id: AT-2468
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, all AT-2466..AT-2467
- branch: `agent-task/at-2468-gah-new-genai-hld-project-multimodal-document-proc`
- allowed files: `06-genai-systems/02-llm-hld-projects/multimodal-document-processing/diagrams/*.mmd`; `06-genai-systems/02-llm-hld-projects/multimodal-document-processing/DESIGN.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI HLD project multimodal-document-processing: diagrams`

### AT-2469: GAH: New GenAI HLD project multimodal-document-processing: Python v1-basic with tests

- id: AT-2469
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-2466..AT-2468
- branch: `agent-task/at-2469-gah-new-genai-hld-project-multimodal-document-proc`
- allowed files: `06-genai-systems/02-llm-hld-projects/multimodal-document-processing/python/v1-basic/`; `06-genai-systems/02-llm-hld-projects/multimodal-document-processing/python/tests/`
- goal: Minimal correct implementation plus tests.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/02-llm-hld-projects/multimodal-document-processing/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New GenAI HLD project multimodal-document-processing: Python v1-basic `

### AT-2470: GAH: New GenAI HLD project multimodal-document-processing: Python v2-extended

- id: AT-2470
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-2466..AT-2469
- branch: `agent-task/at-2470-gah-new-genai-hld-project-multimodal-document-proc`
- allowed files: `06-genai-systems/02-llm-hld-projects/multimodal-document-processing/python/v2-extended/`; `06-genai-systems/02-llm-hld-projects/multimodal-document-processing/python/tests/`
- goal: Concurrency, limits and failure handling named in PITFALLS.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/02-llm-hld-projects/multimodal-document-processing/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New GenAI HLD project multimodal-document-processing: Python v2-extend`

### AT-2471: GAH: New GenAI HLD project multimodal-document-processing: Python v3-optimized

- id: AT-2471
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-2466..AT-2470
- branch: `agent-task/at-2471-gah-new-genai-hld-project-multimodal-document-proc`
- allowed files: `06-genai-systems/02-llm-hld-projects/multimodal-document-processing/python/v3-optimized/`; `06-genai-systems/02-llm-hld-projects/multimodal-document-processing/python/tests/`
- goal: Optimized structure with a measured micro-benchmark in the test file.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/02-llm-hld-projects/multimodal-document-processing/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New GenAI HLD project multimodal-document-processing: Python v3-optimi`

### AT-2472: GAH: New GenAI HLD project llm-cost-governance-platform: core docs

- id: AT-2472
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2472-gah-new-genai-hld-project-llm-cost-governance-plat`
- allowed files: `06-genai-systems/02-llm-hld-projects/llm-cost-governance-platform/PROBLEM.md`; `06-genai-systems/02-llm-hld-projects/llm-cost-governance-platform/APPROACH.md`; `06-genai-systems/02-llm-hld-projects/llm-cost-governance-platform/DESIGN.md`
- goal: Create the folder with PROBLEM.md, APPROACH.md, DESIGN.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI HLD project llm-cost-governance-platform: core docs`

### AT-2473: GAH: New GenAI HLD project llm-cost-governance-platform: remaining docs

- id: AT-2473
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-1787, AT-2472
- branch: `agent-task/at-2473-gah-new-genai-hld-project-llm-cost-governance-plat`
- allowed files: `06-genai-systems/02-llm-hld-projects/llm-cost-governance-platform/PITFALLS.md`; `06-genai-systems/02-llm-hld-projects/llm-cost-governance-platform/COMPARISON.md`; `06-genai-systems/02-llm-hld-projects/llm-cost-governance-platform/RUBRIC.md`; `06-genai-systems/02-llm-hld-projects/llm-cost-governance-platform/FOLLOW-UPS.md`
- goal: Write PITFALLS.md, COMPARISON.md, RUBRIC.md, FOLLOW-UPS.md.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI HLD project llm-cost-governance-platform: remaining docs`

### AT-2474: GAH: New GenAI HLD project llm-cost-governance-platform: diagrams

- id: AT-2474
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, all AT-2472..AT-2473
- branch: `agent-task/at-2474-gah-new-genai-hld-project-llm-cost-governance-plat`
- allowed files: `06-genai-systems/02-llm-hld-projects/llm-cost-governance-platform/diagrams/*.mmd`; `06-genai-systems/02-llm-hld-projects/llm-cost-governance-platform/DESIGN.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI HLD project llm-cost-governance-platform: diagrams`

### AT-2475: GAH: New GenAI HLD project llm-cost-governance-platform: Python v1-basic with tests

- id: AT-2475
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-2472..AT-2474
- branch: `agent-task/at-2475-gah-new-genai-hld-project-llm-cost-governance-plat`
- allowed files: `06-genai-systems/02-llm-hld-projects/llm-cost-governance-platform/python/v1-basic/`; `06-genai-systems/02-llm-hld-projects/llm-cost-governance-platform/python/tests/`
- goal: Minimal correct implementation plus tests.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/02-llm-hld-projects/llm-cost-governance-platform/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New GenAI HLD project llm-cost-governance-platform: Python v1-basic wi`

### AT-2476: GAH: New GenAI HLD project llm-cost-governance-platform: Python v2-extended

- id: AT-2476
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-2472..AT-2475
- branch: `agent-task/at-2476-gah-new-genai-hld-project-llm-cost-governance-plat`
- allowed files: `06-genai-systems/02-llm-hld-projects/llm-cost-governance-platform/python/v2-extended/`; `06-genai-systems/02-llm-hld-projects/llm-cost-governance-platform/python/tests/`
- goal: Concurrency, limits and failure handling named in PITFALLS.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/02-llm-hld-projects/llm-cost-governance-platform/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New GenAI HLD project llm-cost-governance-platform: Python v2-extended`

### AT-2477: GAH: New GenAI HLD project llm-cost-governance-platform: Python v3-optimized

- id: AT-2477
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-2472..AT-2476
- branch: `agent-task/at-2477-gah-new-genai-hld-project-llm-cost-governance-plat`
- allowed files: `06-genai-systems/02-llm-hld-projects/llm-cost-governance-platform/python/v3-optimized/`; `06-genai-systems/02-llm-hld-projects/llm-cost-governance-platform/python/tests/`
- goal: Optimized structure with a measured micro-benchmark in the test file.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/02-llm-hld-projects/llm-cost-governance-platform/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New GenAI HLD project llm-cost-governance-platform: Python v3-optimize`

### AT-2478: GAH: New GenAI HLD project personalized-tutor-system: core docs

- id: AT-2478
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-276, AT-1787
- branch: `agent-task/at-2478-gah-new-genai-hld-project-personalized-tutor-syste`
- allowed files: `06-genai-systems/02-llm-hld-projects/personalized-tutor-system/PROBLEM.md`; `06-genai-systems/02-llm-hld-projects/personalized-tutor-system/APPROACH.md`; `06-genai-systems/02-llm-hld-projects/personalized-tutor-system/DESIGN.md`
- goal: Create the folder with PROBLEM.md, APPROACH.md, DESIGN.md. Original content, section-correct headings, at least 400 words per file.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI HLD project personalized-tutor-system: core docs`

### AT-2479: GAH: New GenAI HLD project personalized-tutor-system: remaining docs

- id: AT-2479
- status: PLANNED
- type: docs | wave: W6 | size: L
- depends_on: AT-1787, AT-2478
- branch: `agent-task/at-2479-gah-new-genai-hld-project-personalized-tutor-syste`
- allowed files: `06-genai-systems/02-llm-hld-projects/personalized-tutor-system/PITFALLS.md`; `06-genai-systems/02-llm-hld-projects/personalized-tutor-system/COMPARISON.md`; `06-genai-systems/02-llm-hld-projects/personalized-tutor-system/RUBRIC.md`; `06-genai-systems/02-llm-hld-projects/personalized-tutor-system/FOLLOW-UPS.md`
- goal: Write PITFALLS.md, COMPARISON.md, RUBRIC.md, FOLLOW-UPS.md.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI HLD project personalized-tutor-system: remaining docs`

### AT-2480: GAH: New GenAI HLD project personalized-tutor-system: diagrams

- id: AT-2480
- status: PLANNED
- type: diagram | wave: W6 | size: S
- depends_on: AT-1787, all AT-2478..AT-2479
- branch: `agent-task/at-2480-gah-new-genai-hld-project-personalized-tutor-syste`
- allowed files: `06-genai-systems/02-llm-hld-projects/personalized-tutor-system/diagrams/*.mmd`; `06-genai-systems/02-llm-hld-projects/personalized-tutor-system/DESIGN.md`
- goal: Two Mermaid sources (structure and key flow), embedded.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: New GenAI HLD project personalized-tutor-system: diagrams`

### AT-2481: GAH: New GenAI HLD project personalized-tutor-system: Python v1-basic with tests

- id: AT-2481
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-276, AT-1787, all AT-2478..AT-2480
- branch: `agent-task/at-2481-gah-new-genai-hld-project-personalized-tutor-syste`
- allowed files: `06-genai-systems/02-llm-hld-projects/personalized-tutor-system/python/v1-basic/`; `06-genai-systems/02-llm-hld-projects/personalized-tutor-system/python/tests/`
- goal: Minimal correct implementation plus tests.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/02-llm-hld-projects/personalized-tutor-system/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New GenAI HLD project personalized-tutor-system: Python v1-basic with `

### AT-2482: GAH: New GenAI HLD project personalized-tutor-system: Python v2-extended

- id: AT-2482
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-2478..AT-2481
- branch: `agent-task/at-2482-gah-new-genai-hld-project-personalized-tutor-syste`
- allowed files: `06-genai-systems/02-llm-hld-projects/personalized-tutor-system/python/v2-extended/`; `06-genai-systems/02-llm-hld-projects/personalized-tutor-system/python/tests/`
- goal: Concurrency, limits and failure handling named in PITFALLS.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/02-llm-hld-projects/personalized-tutor-system/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New GenAI HLD project personalized-tutor-system: Python v2-extended`

### AT-2483: GAH: New GenAI HLD project personalized-tutor-system: Python v3-optimized

- id: AT-2483
- status: PLANNED
- type: code | wave: W6 | size: L
- depends_on: AT-1787, all AT-2478..AT-2482
- branch: `agent-task/at-2483-gah-new-genai-hld-project-personalized-tutor-syste`
- allowed files: `06-genai-systems/02-llm-hld-projects/personalized-tutor-system/python/v3-optimized/`; `06-genai-systems/02-llm-hld-projects/personalized-tutor-system/python/tests/`
- goal: Optimized structure with a measured micro-benchmark in the test file.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/02-llm-hld-projects/personalized-tutor-system/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: New GenAI HLD project personalized-tutor-system: Python v3-optimized`
