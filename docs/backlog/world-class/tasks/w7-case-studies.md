# W7: Case studies and resources (case-studies)

90 tasks, first ID AT-2585, last ID AT-2674 (checkpoints may be interleaved). Global rules and the PR template are in [../README.md](../README.md). Each task is one branch, one commit and one PR; touch only the listed files.

### AT-2585: Case study airbnb-search: add a 10x load what-breaks section

- id: AT-2585
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2585-case-study-airbnb-search-add-a-10x-load-what-break`
- allowed files: `case-studies/airbnb-search/README.md`
- goal: Add numbers on which component fails first at 10x and the fix.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study airbnb-search: add a 10x load what-breaks section`

### AT-2586: Case study airbnb-search: add trade-off decision table

- id: AT-2586
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2585
- branch: `agent-task/at-2586-case-study-airbnb-search-add-trade-off-decision-ta`
- allowed files: `case-studies/airbnb-search/README.md`
- goal: Add a table of three key decisions with alternatives and the reason chosen.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study airbnb-search: add trade-off decision table`

### AT-2587: Case study airbnb-search: add a sourced-facts and assumptions block

- id: AT-2587
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, all AT-2585..AT-2586
- branch: `agent-task/at-2587-case-study-airbnb-search-add-a-sourced-facts-and-a`
- allowed files: `case-studies/airbnb-search/README.md`
- goal: List which figures are public (with the source name and date) and which are assumptions.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study airbnb-search: add a sourced-facts and assumptions block`

### AT-2588: Case study airbnb-search: add interview question set

- id: AT-2588
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, all AT-2585..AT-2587
- branch: `agent-task/at-2588-case-study-airbnb-search-add-interview-question-se`
- allowed files: `case-studies/airbnb-search/README.md`
- goal: Add 6 follow-up questions with short model answers.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study airbnb-search: add interview question set`

### AT-2589: Case study airbnb-search: add a Mermaid architecture diagram

- id: AT-2589
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, all AT-2585..AT-2588
- branch: `agent-task/at-2589-case-study-airbnb-search-add-a-mermaid-architectur`
- allowed files: `case-studies/airbnb-search/README.md`; `case-studies/diagrams/airbnb-search*.mmd`
- goal: Add or refresh the diagram in case-studies/diagrams and embed it.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study airbnb-search: add a Mermaid architecture diagram`

### AT-2590: Case study amazon-orders: add a 10x load what-breaks section

- id: AT-2590
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2590-case-study-amazon-orders-add-a-10x-load-what-break`
- allowed files: `case-studies/amazon-orders/README.md`
- goal: Add numbers on which component fails first at 10x and the fix.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study amazon-orders: add a 10x load what-breaks section`

### AT-2591: Case study amazon-orders: add trade-off decision table

- id: AT-2591
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2590
- branch: `agent-task/at-2591-case-study-amazon-orders-add-trade-off-decision-ta`
- allowed files: `case-studies/amazon-orders/README.md`
- goal: Add a table of three key decisions with alternatives and the reason chosen.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study amazon-orders: add trade-off decision table`

### AT-2592: Case study amazon-orders: add a sourced-facts and assumptions block

- id: AT-2592
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, all AT-2590..AT-2591
- branch: `agent-task/at-2592-case-study-amazon-orders-add-a-sourced-facts-and-a`
- allowed files: `case-studies/amazon-orders/README.md`
- goal: List which figures are public (with the source name and date) and which are assumptions.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study amazon-orders: add a sourced-facts and assumptions block`

### AT-2593: Case study amazon-orders: add interview question set

- id: AT-2593
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, all AT-2590..AT-2592
- branch: `agent-task/at-2593-case-study-amazon-orders-add-interview-question-se`
- allowed files: `case-studies/amazon-orders/README.md`
- goal: Add 6 follow-up questions with short model answers.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study amazon-orders: add interview question set`

### AT-2594: Case study amazon-orders: add a Mermaid architecture diagram

- id: AT-2594
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, all AT-2590..AT-2593
- branch: `agent-task/at-2594-case-study-amazon-orders-add-a-mermaid-architectur`
- allowed files: `case-studies/amazon-orders/README.md`; `case-studies/diagrams/amazon-orders*.mmd`
- goal: Add or refresh the diagram in case-studies/diagrams and embed it.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study amazon-orders: add a Mermaid architecture diagram`

### AT-2595: Case study chatgpt-inference: add a 10x load what-breaks section

- id: AT-2595
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2595-case-study-chatgpt-inference-add-a-10x-load-what-b`
- allowed files: `case-studies/chatgpt-inference/README.md`
- goal: Add numbers on which component fails first at 10x and the fix.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study chatgpt-inference: add a 10x load what-breaks section`

### AT-2596: Case study chatgpt-inference: add trade-off decision table

- id: AT-2596
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2595
- branch: `agent-task/at-2596-case-study-chatgpt-inference-add-trade-off-decisio`
- allowed files: `case-studies/chatgpt-inference/README.md`
- goal: Add a table of three key decisions with alternatives and the reason chosen.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study chatgpt-inference: add trade-off decision table`

### AT-2597: Case study chatgpt-inference: add a sourced-facts and assumptions block

- id: AT-2597
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, all AT-2595..AT-2596
- branch: `agent-task/at-2597-case-study-chatgpt-inference-add-a-sourced-facts-a`
- allowed files: `case-studies/chatgpt-inference/README.md`
- goal: List which figures are public (with the source name and date) and which are assumptions.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study chatgpt-inference: add a sourced-facts and assumptions bloc`

### AT-2598: Case study chatgpt-inference: add interview question set

- id: AT-2598
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, all AT-2595..AT-2597
- branch: `agent-task/at-2598-case-study-chatgpt-inference-add-interview-questio`
- allowed files: `case-studies/chatgpt-inference/README.md`
- goal: Add 6 follow-up questions with short model answers.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study chatgpt-inference: add interview question set`

### AT-2599: Case study chatgpt-inference: add a Mermaid architecture diagram

- id: AT-2599
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, all AT-2595..AT-2598
- branch: `agent-task/at-2599-case-study-chatgpt-inference-add-a-mermaid-archite`
- allowed files: `case-studies/chatgpt-inference/README.md`; `case-studies/diagrams/chatgpt-inference*.mmd`
- goal: Add or refresh the diagram in case-studies/diagrams and embed it.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study chatgpt-inference: add a Mermaid architecture diagram`

### AT-2600: Case study discord-messaging-storage: add a 10x load what-breaks section

- id: AT-2600
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2600-case-study-discord-messaging-storage-add-a-10x-loa`
- allowed files: `case-studies/discord-messaging-storage/README.md`
- goal: Add numbers on which component fails first at 10x and the fix.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study discord-messaging-storage: add a 10x load what-breaks secti`

### AT-2601: Case study discord-messaging-storage: add trade-off decision table

- id: AT-2601
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2600
- branch: `agent-task/at-2601-case-study-discord-messaging-storage-add-trade-off`
- allowed files: `case-studies/discord-messaging-storage/README.md`
- goal: Add a table of three key decisions with alternatives and the reason chosen.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study discord-messaging-storage: add trade-off decision table`

### AT-2602: Case study discord-messaging-storage: add a sourced-facts and assumptions block

- id: AT-2602
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, all AT-2600..AT-2601
- branch: `agent-task/at-2602-case-study-discord-messaging-storage-add-a-sourced`
- allowed files: `case-studies/discord-messaging-storage/README.md`
- goal: List which figures are public (with the source name and date) and which are assumptions.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study discord-messaging-storage: add a sourced-facts and assumpti`

### AT-2603: Case study discord-messaging-storage: add interview question set

- id: AT-2603
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, all AT-2600..AT-2602
- branch: `agent-task/at-2603-case-study-discord-messaging-storage-add-interview`
- allowed files: `case-studies/discord-messaging-storage/README.md`
- goal: Add 6 follow-up questions with short model answers.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study discord-messaging-storage: add interview question set`

### AT-2604: Case study discord-messaging-storage: add a Mermaid architecture diagram

- id: AT-2604
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, all AT-2600..AT-2603
- branch: `agent-task/at-2604-case-study-discord-messaging-storage-add-a-mermaid`
- allowed files: `case-studies/discord-messaging-storage/README.md`; `case-studies/diagrams/discord-messaging-storage*.mmd`
- goal: Add or refresh the diagram in case-studies/diagrams and embed it.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study discord-messaging-storage: add a Mermaid architecture diagr`

### AT-2605: Case study github-copilot: add a 10x load what-breaks section

- id: AT-2605
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2605-case-study-github-copilot-add-a-10x-load-what-brea`
- allowed files: `case-studies/github-copilot/README.md`
- goal: Add numbers on which component fails first at 10x and the fix.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study github-copilot: add a 10x load what-breaks section`

### AT-2606: Case study github-copilot: add trade-off decision table

- id: AT-2606
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2605
- branch: `agent-task/at-2606-case-study-github-copilot-add-trade-off-decision-t`
- allowed files: `case-studies/github-copilot/README.md`
- goal: Add a table of three key decisions with alternatives and the reason chosen.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study github-copilot: add trade-off decision table`

### AT-2607: Case study github-copilot: add a sourced-facts and assumptions block

- id: AT-2607
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, all AT-2605..AT-2606
- branch: `agent-task/at-2607-case-study-github-copilot-add-a-sourced-facts-and`
- allowed files: `case-studies/github-copilot/README.md`
- goal: List which figures are public (with the source name and date) and which are assumptions.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study github-copilot: add a sourced-facts and assumptions block`

### AT-2608: Case study github-copilot: add interview question set

- id: AT-2608
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, all AT-2605..AT-2607
- branch: `agent-task/at-2608-case-study-github-copilot-add-interview-question-s`
- allowed files: `case-studies/github-copilot/README.md`
- goal: Add 6 follow-up questions with short model answers.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study github-copilot: add interview question set`

### AT-2609: Case study github-copilot: add a Mermaid architecture diagram

- id: AT-2609
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, all AT-2605..AT-2608
- branch: `agent-task/at-2609-case-study-github-copilot-add-a-mermaid-architectu`
- allowed files: `case-studies/github-copilot/README.md`; `case-studies/diagrams/github-copilot*.mmd`
- goal: Add or refresh the diagram in case-studies/diagrams and embed it.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study github-copilot: add a Mermaid architecture diagram`

### AT-2610: Case study google-spanner-truetime: add a 10x load what-breaks section

- id: AT-2610
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2610-case-study-google-spanner-truetime-add-a-10x-load`
- allowed files: `case-studies/google-spanner-truetime/README.md`
- goal: Add numbers on which component fails first at 10x and the fix.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study google-spanner-truetime: add a 10x load what-breaks section`

### AT-2611: Case study google-spanner-truetime: add trade-off decision table

- id: AT-2611
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2610
- branch: `agent-task/at-2611-case-study-google-spanner-truetime-add-trade-off-d`
- allowed files: `case-studies/google-spanner-truetime/README.md`
- goal: Add a table of three key decisions with alternatives and the reason chosen.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study google-spanner-truetime: add trade-off decision table`

### AT-2612: Case study google-spanner-truetime: add a sourced-facts and assumptions block

- id: AT-2612
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, all AT-2610..AT-2611
- branch: `agent-task/at-2612-case-study-google-spanner-truetime-add-a-sourced-f`
- allowed files: `case-studies/google-spanner-truetime/README.md`
- goal: List which figures are public (with the source name and date) and which are assumptions.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study google-spanner-truetime: add a sourced-facts and assumption`

### AT-2613: Case study google-spanner-truetime: add interview question set

- id: AT-2613
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, all AT-2610..AT-2612
- branch: `agent-task/at-2613-case-study-google-spanner-truetime-add-interview-q`
- allowed files: `case-studies/google-spanner-truetime/README.md`
- goal: Add 6 follow-up questions with short model answers.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study google-spanner-truetime: add interview question set`

### AT-2614: Case study google-spanner-truetime: add a Mermaid architecture diagram

- id: AT-2614
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, all AT-2610..AT-2613
- branch: `agent-task/at-2614-case-study-google-spanner-truetime-add-a-mermaid-a`
- allowed files: `case-studies/google-spanner-truetime/README.md`; `case-studies/diagrams/google-spanner-truetime*.mmd`
- goal: Add or refresh the diagram in case-studies/diagrams and embed it.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study google-spanner-truetime: add a Mermaid architecture diagram`

### AT-2615: Case study instagram-feed: add a 10x load what-breaks section

- id: AT-2615
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2615-case-study-instagram-feed-add-a-10x-load-what-brea`
- allowed files: `case-studies/instagram-feed/README.md`
- goal: Add numbers on which component fails first at 10x and the fix.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study instagram-feed: add a 10x load what-breaks section`

### AT-2616: Case study instagram-feed: add trade-off decision table

- id: AT-2616
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2615
- branch: `agent-task/at-2616-case-study-instagram-feed-add-trade-off-decision-t`
- allowed files: `case-studies/instagram-feed/README.md`
- goal: Add a table of three key decisions with alternatives and the reason chosen.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study instagram-feed: add trade-off decision table`

### AT-2617: Case study instagram-feed: add a sourced-facts and assumptions block

- id: AT-2617
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, all AT-2615..AT-2616
- branch: `agent-task/at-2617-case-study-instagram-feed-add-a-sourced-facts-and`
- allowed files: `case-studies/instagram-feed/README.md`
- goal: List which figures are public (with the source name and date) and which are assumptions.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study instagram-feed: add a sourced-facts and assumptions block`

### AT-2618: Case study instagram-feed: add interview question set

- id: AT-2618
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, all AT-2615..AT-2617
- branch: `agent-task/at-2618-case-study-instagram-feed-add-interview-question-s`
- allowed files: `case-studies/instagram-feed/README.md`
- goal: Add 6 follow-up questions with short model answers.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study instagram-feed: add interview question set`

### AT-2619: Case study instagram-feed: add a Mermaid architecture diagram

- id: AT-2619
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, all AT-2615..AT-2618
- branch: `agent-task/at-2619-case-study-instagram-feed-add-a-mermaid-architectu`
- allowed files: `case-studies/instagram-feed/README.md`; `case-studies/diagrams/instagram-feed*.mmd`
- goal: Add or refresh the diagram in case-studies/diagrams and embed it.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study instagram-feed: add a Mermaid architecture diagram`

### AT-2620: Case study linkedin-feed: add a 10x load what-breaks section

- id: AT-2620
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2620-case-study-linkedin-feed-add-a-10x-load-what-break`
- allowed files: `case-studies/linkedin-feed/README.md`
- goal: Add numbers on which component fails first at 10x and the fix.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study linkedin-feed: add a 10x load what-breaks section`

### AT-2621: Case study linkedin-feed: add trade-off decision table

- id: AT-2621
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2620
- branch: `agent-task/at-2621-case-study-linkedin-feed-add-trade-off-decision-ta`
- allowed files: `case-studies/linkedin-feed/README.md`
- goal: Add a table of three key decisions with alternatives and the reason chosen.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study linkedin-feed: add trade-off decision table`

### AT-2622: Case study linkedin-feed: add a sourced-facts and assumptions block

- id: AT-2622
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, all AT-2620..AT-2621
- branch: `agent-task/at-2622-case-study-linkedin-feed-add-a-sourced-facts-and-a`
- allowed files: `case-studies/linkedin-feed/README.md`
- goal: List which figures are public (with the source name and date) and which are assumptions.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study linkedin-feed: add a sourced-facts and assumptions block`

### AT-2623: Case study linkedin-feed: add interview question set

- id: AT-2623
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, all AT-2620..AT-2622
- branch: `agent-task/at-2623-case-study-linkedin-feed-add-interview-question-se`
- allowed files: `case-studies/linkedin-feed/README.md`
- goal: Add 6 follow-up questions with short model answers.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study linkedin-feed: add interview question set`

### AT-2624: Case study linkedin-feed: add a Mermaid architecture diagram

- id: AT-2624
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, all AT-2620..AT-2623
- branch: `agent-task/at-2624-case-study-linkedin-feed-add-a-mermaid-architectur`
- allowed files: `case-studies/linkedin-feed/README.md`; `case-studies/diagrams/linkedin-feed*.mmd`
- goal: Add or refresh the diagram in case-studies/diagrams and embed it.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study linkedin-feed: add a Mermaid architecture diagram`

### AT-2625: Case study meta-memcache-tao: add a 10x load what-breaks section

- id: AT-2625
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2625-case-study-meta-memcache-tao-add-a-10x-load-what-b`
- allowed files: `case-studies/meta-memcache-tao/README.md`
- goal: Add numbers on which component fails first at 10x and the fix.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study meta-memcache-tao: add a 10x load what-breaks section`

### AT-2626: Case study meta-memcache-tao: add trade-off decision table

- id: AT-2626
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2625
- branch: `agent-task/at-2626-case-study-meta-memcache-tao-add-trade-off-decisio`
- allowed files: `case-studies/meta-memcache-tao/README.md`
- goal: Add a table of three key decisions with alternatives and the reason chosen.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study meta-memcache-tao: add trade-off decision table`

### AT-2627: Case study meta-memcache-tao: add a sourced-facts and assumptions block

- id: AT-2627
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, all AT-2625..AT-2626
- branch: `agent-task/at-2627-case-study-meta-memcache-tao-add-a-sourced-facts-a`
- allowed files: `case-studies/meta-memcache-tao/README.md`
- goal: List which figures are public (with the source name and date) and which are assumptions.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study meta-memcache-tao: add a sourced-facts and assumptions bloc`

### AT-2628: Case study meta-memcache-tao: add interview question set

- id: AT-2628
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, all AT-2625..AT-2627
- branch: `agent-task/at-2628-case-study-meta-memcache-tao-add-interview-questio`
- allowed files: `case-studies/meta-memcache-tao/README.md`
- goal: Add 6 follow-up questions with short model answers.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study meta-memcache-tao: add interview question set`

### AT-2629: Case study meta-memcache-tao: add a Mermaid architecture diagram

- id: AT-2629
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, all AT-2625..AT-2628
- branch: `agent-task/at-2629-case-study-meta-memcache-tao-add-a-mermaid-archite`
- allowed files: `case-studies/meta-memcache-tao/README.md`; `case-studies/diagrams/meta-memcache-tao*.mmd`
- goal: Add or refresh the diagram in case-studies/diagrams and embed it.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study meta-memcache-tao: add a Mermaid architecture diagram`

### AT-2630: Case study netflix-streaming: add a 10x load what-breaks section

- id: AT-2630
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2630-case-study-netflix-streaming-add-a-10x-load-what-b`
- allowed files: `case-studies/netflix-streaming/README.md`
- goal: Add numbers on which component fails first at 10x and the fix.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study netflix-streaming: add a 10x load what-breaks section`

### AT-2631: Case study netflix-streaming: add trade-off decision table

- id: AT-2631
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2630
- branch: `agent-task/at-2631-case-study-netflix-streaming-add-trade-off-decisio`
- allowed files: `case-studies/netflix-streaming/README.md`
- goal: Add a table of three key decisions with alternatives and the reason chosen.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study netflix-streaming: add trade-off decision table`

### AT-2632: Case study netflix-streaming: add a sourced-facts and assumptions block

- id: AT-2632
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, all AT-2630..AT-2631
- branch: `agent-task/at-2632-case-study-netflix-streaming-add-a-sourced-facts-a`
- allowed files: `case-studies/netflix-streaming/README.md`
- goal: List which figures are public (with the source name and date) and which are assumptions.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study netflix-streaming: add a sourced-facts and assumptions bloc`

### AT-2633: Case study netflix-streaming: add interview question set

- id: AT-2633
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, all AT-2630..AT-2632
- branch: `agent-task/at-2633-case-study-netflix-streaming-add-interview-questio`
- allowed files: `case-studies/netflix-streaming/README.md`
- goal: Add 6 follow-up questions with short model answers.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study netflix-streaming: add interview question set`

### AT-2634: Case study netflix-streaming: add a Mermaid architecture diagram

- id: AT-2634
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, all AT-2630..AT-2633
- branch: `agent-task/at-2634-case-study-netflix-streaming-add-a-mermaid-archite`
- allowed files: `case-studies/netflix-streaming/README.md`; `case-studies/diagrams/netflix-streaming*.mmd`
- goal: Add or refresh the diagram in case-studies/diagrams and embed it.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study netflix-streaming: add a Mermaid architecture diagram`

### AT-2635: Case study shopify-flash-sale: add a 10x load what-breaks section

- id: AT-2635
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2635-case-study-shopify-flash-sale-add-a-10x-load-what`
- allowed files: `case-studies/shopify-flash-sale/README.md`
- goal: Add numbers on which component fails first at 10x and the fix.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study shopify-flash-sale: add a 10x load what-breaks section`

### AT-2636: Case study shopify-flash-sale: add trade-off decision table

- id: AT-2636
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2635
- branch: `agent-task/at-2636-case-study-shopify-flash-sale-add-trade-off-decisi`
- allowed files: `case-studies/shopify-flash-sale/README.md`
- goal: Add a table of three key decisions with alternatives and the reason chosen.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study shopify-flash-sale: add trade-off decision table`

### AT-2637: Case study shopify-flash-sale: add a sourced-facts and assumptions block

- id: AT-2637
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, all AT-2635..AT-2636
- branch: `agent-task/at-2637-case-study-shopify-flash-sale-add-a-sourced-facts`
- allowed files: `case-studies/shopify-flash-sale/README.md`
- goal: List which figures are public (with the source name and date) and which are assumptions.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study shopify-flash-sale: add a sourced-facts and assumptions blo`

### AT-2638: Case study shopify-flash-sale: add interview question set

- id: AT-2638
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, all AT-2635..AT-2637
- branch: `agent-task/at-2638-case-study-shopify-flash-sale-add-interview-questi`
- allowed files: `case-studies/shopify-flash-sale/README.md`
- goal: Add 6 follow-up questions with short model answers.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study shopify-flash-sale: add interview question set`

### AT-2639: Case study shopify-flash-sale: add a Mermaid architecture diagram

- id: AT-2639
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, all AT-2635..AT-2638
- branch: `agent-task/at-2639-case-study-shopify-flash-sale-add-a-mermaid-archit`
- allowed files: `case-studies/shopify-flash-sale/README.md`; `case-studies/diagrams/shopify-flash-sale*.mmd`
- goal: Add or refresh the diagram in case-studies/diagrams and embed it.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study shopify-flash-sale: add a Mermaid architecture diagram`

### AT-2640: Case study snowflake-data-warehouse: add a 10x load what-breaks section

- id: AT-2640
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2640-case-study-snowflake-data-warehouse-add-a-10x-load`
- allowed files: `case-studies/snowflake-data-warehouse/README.md`
- goal: Add numbers on which component fails first at 10x and the fix.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study snowflake-data-warehouse: add a 10x load what-breaks sectio`

### AT-2641: Case study snowflake-data-warehouse: add trade-off decision table

- id: AT-2641
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2640
- branch: `agent-task/at-2641-case-study-snowflake-data-warehouse-add-trade-off`
- allowed files: `case-studies/snowflake-data-warehouse/README.md`
- goal: Add a table of three key decisions with alternatives and the reason chosen.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study snowflake-data-warehouse: add trade-off decision table`

### AT-2642: Case study snowflake-data-warehouse: add a sourced-facts and assumptions block

- id: AT-2642
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, all AT-2640..AT-2641
- branch: `agent-task/at-2642-case-study-snowflake-data-warehouse-add-a-sourced`
- allowed files: `case-studies/snowflake-data-warehouse/README.md`
- goal: List which figures are public (with the source name and date) and which are assumptions.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study snowflake-data-warehouse: add a sourced-facts and assumptio`

### AT-2643: Case study snowflake-data-warehouse: add interview question set

- id: AT-2643
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, all AT-2640..AT-2642
- branch: `agent-task/at-2643-case-study-snowflake-data-warehouse-add-interview`
- allowed files: `case-studies/snowflake-data-warehouse/README.md`
- goal: Add 6 follow-up questions with short model answers.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study snowflake-data-warehouse: add interview question set`

### AT-2644: Case study snowflake-data-warehouse: add a Mermaid architecture diagram

- id: AT-2644
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, all AT-2640..AT-2643
- branch: `agent-task/at-2644-case-study-snowflake-data-warehouse-add-a-mermaid`
- allowed files: `case-studies/snowflake-data-warehouse/README.md`; `case-studies/diagrams/snowflake-data-warehouse*.mmd`
- goal: Add or refresh the diagram in case-studies/diagrams and embed it.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study snowflake-data-warehouse: add a Mermaid architecture diagra`

### AT-2645: Case study spotify-streaming: add a 10x load what-breaks section

- id: AT-2645
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2645-case-study-spotify-streaming-add-a-10x-load-what-b`
- allowed files: `case-studies/spotify-streaming/README.md`
- goal: Add numbers on which component fails first at 10x and the fix.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study spotify-streaming: add a 10x load what-breaks section`

### AT-2646: Case study spotify-streaming: add trade-off decision table

- id: AT-2646
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2645
- branch: `agent-task/at-2646-case-study-spotify-streaming-add-trade-off-decisio`
- allowed files: `case-studies/spotify-streaming/README.md`
- goal: Add a table of three key decisions with alternatives and the reason chosen.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study spotify-streaming: add trade-off decision table`

### AT-2647: Case study spotify-streaming: add a sourced-facts and assumptions block

- id: AT-2647
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, all AT-2645..AT-2646
- branch: `agent-task/at-2647-case-study-spotify-streaming-add-a-sourced-facts-a`
- allowed files: `case-studies/spotify-streaming/README.md`
- goal: List which figures are public (with the source name and date) and which are assumptions.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study spotify-streaming: add a sourced-facts and assumptions bloc`

### AT-2648: Case study spotify-streaming: add interview question set

- id: AT-2648
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, all AT-2645..AT-2647
- branch: `agent-task/at-2648-case-study-spotify-streaming-add-interview-questio`
- allowed files: `case-studies/spotify-streaming/README.md`
- goal: Add 6 follow-up questions with short model answers.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study spotify-streaming: add interview question set`

### AT-2649: Case study spotify-streaming: add a Mermaid architecture diagram

- id: AT-2649
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, all AT-2645..AT-2648
- branch: `agent-task/at-2649-case-study-spotify-streaming-add-a-mermaid-archite`
- allowed files: `case-studies/spotify-streaming/README.md`; `case-studies/diagrams/spotify-streaming*.mmd`
- goal: Add or refresh the diagram in case-studies/diagrams and embed it.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study spotify-streaming: add a Mermaid architecture diagram`

### AT-2650: Case study stripe-ledger-engine: add a 10x load what-breaks section

- id: AT-2650
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2650-case-study-stripe-ledger-engine-add-a-10x-load-wha`
- allowed files: `case-studies/stripe-ledger-engine/README.md`
- goal: Add numbers on which component fails first at 10x and the fix.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study stripe-ledger-engine: add a 10x load what-breaks section`

### AT-2651: Case study stripe-ledger-engine: add trade-off decision table

- id: AT-2651
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2650
- branch: `agent-task/at-2651-case-study-stripe-ledger-engine-add-trade-off-deci`
- allowed files: `case-studies/stripe-ledger-engine/README.md`
- goal: Add a table of three key decisions with alternatives and the reason chosen.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study stripe-ledger-engine: add trade-off decision table`

### AT-2652: Case study stripe-ledger-engine: add a sourced-facts and assumptions block

- id: AT-2652
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, all AT-2650..AT-2651
- branch: `agent-task/at-2652-case-study-stripe-ledger-engine-add-a-sourced-fact`
- allowed files: `case-studies/stripe-ledger-engine/README.md`
- goal: List which figures are public (with the source name and date) and which are assumptions.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study stripe-ledger-engine: add a sourced-facts and assumptions b`

### AT-2653: Case study stripe-ledger-engine: add interview question set

- id: AT-2653
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, all AT-2650..AT-2652
- branch: `agent-task/at-2653-case-study-stripe-ledger-engine-add-interview-ques`
- allowed files: `case-studies/stripe-ledger-engine/README.md`
- goal: Add 6 follow-up questions with short model answers.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study stripe-ledger-engine: add interview question set`

### AT-2654: Case study stripe-ledger-engine: add a Mermaid architecture diagram

- id: AT-2654
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, all AT-2650..AT-2653
- branch: `agent-task/at-2654-case-study-stripe-ledger-engine-add-a-mermaid-arch`
- allowed files: `case-studies/stripe-ledger-engine/README.md`; `case-studies/diagrams/stripe-ledger-engine*.mmd`
- goal: Add or refresh the diagram in case-studies/diagrams and embed it.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study stripe-ledger-engine: add a Mermaid architecture diagram`

### AT-2655: Case study twitter-timeline: add a 10x load what-breaks section

- id: AT-2655
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2655-case-study-twitter-timeline-add-a-10x-load-what-br`
- allowed files: `case-studies/twitter-timeline/README.md`
- goal: Add numbers on which component fails first at 10x and the fix.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study twitter-timeline: add a 10x load what-breaks section`

### AT-2656: Case study twitter-timeline: add trade-off decision table

- id: AT-2656
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2655
- branch: `agent-task/at-2656-case-study-twitter-timeline-add-trade-off-decision`
- allowed files: `case-studies/twitter-timeline/README.md`
- goal: Add a table of three key decisions with alternatives and the reason chosen.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study twitter-timeline: add trade-off decision table`

### AT-2657: Case study twitter-timeline: add a sourced-facts and assumptions block

- id: AT-2657
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, all AT-2655..AT-2656
- branch: `agent-task/at-2657-case-study-twitter-timeline-add-a-sourced-facts-an`
- allowed files: `case-studies/twitter-timeline/README.md`
- goal: List which figures are public (with the source name and date) and which are assumptions.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study twitter-timeline: add a sourced-facts and assumptions block`

### AT-2658: Case study twitter-timeline: add interview question set

- id: AT-2658
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, all AT-2655..AT-2657
- branch: `agent-task/at-2658-case-study-twitter-timeline-add-interview-question`
- allowed files: `case-studies/twitter-timeline/README.md`
- goal: Add 6 follow-up questions with short model answers.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study twitter-timeline: add interview question set`

### AT-2659: Case study twitter-timeline: add a Mermaid architecture diagram

- id: AT-2659
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, all AT-2655..AT-2658
- branch: `agent-task/at-2659-case-study-twitter-timeline-add-a-mermaid-architec`
- allowed files: `case-studies/twitter-timeline/README.md`; `case-studies/diagrams/twitter-timeline*.mmd`
- goal: Add or refresh the diagram in case-studies/diagrams and embed it.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study twitter-timeline: add a Mermaid architecture diagram`

### AT-2660: Case study uber-realtime: add a 10x load what-breaks section

- id: AT-2660
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2660-case-study-uber-realtime-add-a-10x-load-what-break`
- allowed files: `case-studies/uber-realtime/README.md`
- goal: Add numbers on which component fails first at 10x and the fix.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study uber-realtime: add a 10x load what-breaks section`

### AT-2661: Case study uber-realtime: add trade-off decision table

- id: AT-2661
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2660
- branch: `agent-task/at-2661-case-study-uber-realtime-add-trade-off-decision-ta`
- allowed files: `case-studies/uber-realtime/README.md`
- goal: Add a table of three key decisions with alternatives and the reason chosen.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study uber-realtime: add trade-off decision table`

### AT-2662: Case study uber-realtime: add a sourced-facts and assumptions block

- id: AT-2662
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, all AT-2660..AT-2661
- branch: `agent-task/at-2662-case-study-uber-realtime-add-a-sourced-facts-and-a`
- allowed files: `case-studies/uber-realtime/README.md`
- goal: List which figures are public (with the source name and date) and which are assumptions.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study uber-realtime: add a sourced-facts and assumptions block`

### AT-2663: Case study uber-realtime: add interview question set

- id: AT-2663
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, all AT-2660..AT-2662
- branch: `agent-task/at-2663-case-study-uber-realtime-add-interview-question-se`
- allowed files: `case-studies/uber-realtime/README.md`
- goal: Add 6 follow-up questions with short model answers.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study uber-realtime: add interview question set`

### AT-2664: Case study uber-realtime: add a Mermaid architecture diagram

- id: AT-2664
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, all AT-2660..AT-2663
- branch: `agent-task/at-2664-case-study-uber-realtime-add-a-mermaid-architectur`
- allowed files: `case-studies/uber-realtime/README.md`; `case-studies/diagrams/uber-realtime*.mmd`
- goal: Add or refresh the diagram in case-studies/diagrams and embed it.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study uber-realtime: add a Mermaid architecture diagram`

### AT-2665: Case study whatsapp-messaging: add a 10x load what-breaks section

- id: AT-2665
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2665-case-study-whatsapp-messaging-add-a-10x-load-what`
- allowed files: `case-studies/whatsapp-messaging/README.md`
- goal: Add numbers on which component fails first at 10x and the fix.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study whatsapp-messaging: add a 10x load what-breaks section`

### AT-2666: Case study whatsapp-messaging: add trade-off decision table

- id: AT-2666
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2665
- branch: `agent-task/at-2666-case-study-whatsapp-messaging-add-trade-off-decisi`
- allowed files: `case-studies/whatsapp-messaging/README.md`
- goal: Add a table of three key decisions with alternatives and the reason chosen.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study whatsapp-messaging: add trade-off decision table`

### AT-2667: Case study whatsapp-messaging: add a sourced-facts and assumptions block

- id: AT-2667
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, all AT-2665..AT-2666
- branch: `agent-task/at-2667-case-study-whatsapp-messaging-add-a-sourced-facts`
- allowed files: `case-studies/whatsapp-messaging/README.md`
- goal: List which figures are public (with the source name and date) and which are assumptions.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study whatsapp-messaging: add a sourced-facts and assumptions blo`

### AT-2668: Case study whatsapp-messaging: add interview question set

- id: AT-2668
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, all AT-2665..AT-2667
- branch: `agent-task/at-2668-case-study-whatsapp-messaging-add-interview-questi`
- allowed files: `case-studies/whatsapp-messaging/README.md`
- goal: Add 6 follow-up questions with short model answers.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study whatsapp-messaging: add interview question set`

### AT-2669: Case study whatsapp-messaging: add a Mermaid architecture diagram

- id: AT-2669
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, all AT-2665..AT-2668
- branch: `agent-task/at-2669-case-study-whatsapp-messaging-add-a-mermaid-archit`
- allowed files: `case-studies/whatsapp-messaging/README.md`; `case-studies/diagrams/whatsapp-messaging*.mmd`
- goal: Add or refresh the diagram in case-studies/diagrams and embed it.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study whatsapp-messaging: add a Mermaid architecture diagram`

### AT-2670: Case study youtube-video: add a 10x load what-breaks section

- id: AT-2670
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2670-case-study-youtube-video-add-a-10x-load-what-break`
- allowed files: `case-studies/youtube-video/README.md`
- goal: Add numbers on which component fails first at 10x and the fix.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study youtube-video: add a 10x load what-breaks section`

### AT-2671: Case study youtube-video: add trade-off decision table

- id: AT-2671
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2670
- branch: `agent-task/at-2671-case-study-youtube-video-add-trade-off-decision-ta`
- allowed files: `case-studies/youtube-video/README.md`
- goal: Add a table of three key decisions with alternatives and the reason chosen.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study youtube-video: add trade-off decision table`

### AT-2672: Case study youtube-video: add a sourced-facts and assumptions block

- id: AT-2672
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, all AT-2670..AT-2671
- branch: `agent-task/at-2672-case-study-youtube-video-add-a-sourced-facts-and-a`
- allowed files: `case-studies/youtube-video/README.md`
- goal: List which figures are public (with the source name and date) and which are assumptions.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study youtube-video: add a sourced-facts and assumptions block`

### AT-2673: Case study youtube-video: add interview question set

- id: AT-2673
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, all AT-2670..AT-2672
- branch: `agent-task/at-2673-case-study-youtube-video-add-interview-question-se`
- allowed files: `case-studies/youtube-video/README.md`
- goal: Add 6 follow-up questions with short model answers.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study youtube-video: add interview question set`

### AT-2674: Case study youtube-video: add a Mermaid architecture diagram

- id: AT-2674
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, all AT-2670..AT-2673
- branch: `agent-task/at-2674-case-study-youtube-video-add-a-mermaid-architectur`
- allowed files: `case-studies/youtube-video/README.md`; `case-studies/diagrams/youtube-video*.mmd`
- goal: Add or refresh the diagram in case-studies/diagrams and embed it.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Case study youtube-video: add a Mermaid architecture diagram`
