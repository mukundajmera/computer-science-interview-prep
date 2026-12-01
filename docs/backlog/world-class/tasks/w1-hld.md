# W1: Heading consistency (hld)

47 tasks, first ID AT-332, last ID AT-378 (checkpoints may be interleaved). Global rules and the PR template are in [../README.md](../README.md). Each task is one branch, one commit and one PR; touch only the listed files.

### AT-332: HLD: Align section headings in ad-click-aggregator

- id: AT-332
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-332-hld-align-section-headings-in-ad-click-aggregator`
- allowed files: `04-hld-projects/ad-click-aggregator/FOLLOW-UPS.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to ad-click-aggregator: FOLLOW-UPS.md lacks beginner vs staff, senior level, mid level, staff level. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in ad-click-aggregator`

### AT-333: HLD: Align section headings in api-gateway

- id: AT-333
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-333-hld-align-section-headings-in-api-gateway`
- allowed files: `04-hld-projects/api-gateway/DESIGN.md`; `04-hld-projects/api-gateway/FOLLOW-UPS.md`; `04-hld-projects/api-gateway/PROBLEM.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to api-gateway: DESIGN.md lacks 7  tradeoffs and decisions; FOLLOW-UPS.md lacks interviewer probes to prepare; PROBLEM.md lacks related links. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in api-gateway`

### AT-334: HLD: Align section headings in bot-detection

- id: AT-334
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-334-hld-align-section-headings-in-bot-detection`
- allowed files: `04-hld-projects/bot-detection/DESIGN.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to bot-detection: DESIGN.md lacks 1  requirements and constraints, 5  highlevel architecture, 4  core entities and data model, 3  api  system interface. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in bot-detection`

### AT-335: HLD: Align section headings in bot-detection-platform

- id: AT-335
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-335-hld-align-section-headings-in-bot-detection-platfo`
- allowed files: `04-hld-projects/bot-detection-platform/DESIGN.md`; `04-hld-projects/bot-detection-platform/FOLLOW-UPS.md`; `04-hld-projects/bot-detection-platform/PROBLEM.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to bot-detection-platform: DESIGN.md lacks 1  requirements and constraints, 5  highlevel architecture, 4  core entities and data model, 3  api  system interface; FOLLOW-UPS.md lacks interviewer probes to prepare; PROBLEM.md lacks related links. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in bot-detection-platform`

### AT-336: HLD: Align section headings in chat-service

- id: AT-336
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-336-hld-align-section-headings-in-chat-service`
- allowed files: `04-hld-projects/chat-service/COMPARISON.md`; `04-hld-projects/chat-service/DESIGN.md`; `04-hld-projects/chat-service/FOLLOW-UPS.md`; `04-hld-projects/chat-service/PROBLEM.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to chat-service: COMPARISON.md lacks beginner vs staff; DESIGN.md lacks 1  requirements and constraints, 5  highlevel architecture, 4  core entities and data model, 3  api  system interface; FOLLOW-UPS.md lacks beginner vs staff, senior level, mid level, staff level; PROBLEM.md lacks requirements and constraints, related links. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in chat-service`

### AT-337: HLD: Align section headings in content-delivery-network

- id: AT-337
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-337-hld-align-section-headings-in-content-delivery-net`
- allowed files: `04-hld-projects/content-delivery-network/DESIGN.md`; `04-hld-projects/content-delivery-network/FOLLOW-UPS.md`; `04-hld-projects/content-delivery-network/PROBLEM.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to content-delivery-network: DESIGN.md lacks 3  api  system interface, 7  tradeoffs and decisions; FOLLOW-UPS.md lacks staff level, interviewer probes to prepare; PROBLEM.md lacks related links. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in content-delivery-network`

### AT-338: HLD: Align section headings in content-moderation-platform

- id: AT-338
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-338-hld-align-section-headings-in-content-moderation-p`
- allowed files: `04-hld-projects/content-moderation-platform/DESIGN.md`; `04-hld-projects/content-moderation-platform/FOLLOW-UPS.md`; `04-hld-projects/content-moderation-platform/PROBLEM.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to content-moderation-platform: DESIGN.md lacks 1  requirements and constraints, 5  highlevel architecture, 4  core entities and data model, 3  api  system interface; FOLLOW-UPS.md lacks interviewer probes to prepare; PROBLEM.md lacks related links. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in content-moderation-platform`

### AT-339: HLD: Align section headings in digital-wallet

- id: AT-339
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-339-hld-align-section-headings-in-digital-wallet`
- allowed files: `04-hld-projects/digital-wallet/COMPARISON.md`; `04-hld-projects/digital-wallet/PROBLEM.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to digital-wallet: COMPARISON.md lacks beginner vs staff; PROBLEM.md lacks problem statement, requirements and constraints, related links. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in digital-wallet`

### AT-340: HLD: Align section headings in distributed-cloud-storage-s3

- id: AT-340
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-340-hld-align-section-headings-in-distributed-cloud-st`
- allowed files: `04-hld-projects/distributed-cloud-storage-s3/FOLLOW-UPS.md`; `04-hld-projects/distributed-cloud-storage-s3/PROBLEM.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to distributed-cloud-storage-s3: FOLLOW-UPS.md lacks interviewer probes to prepare; PROBLEM.md lacks problem statement, requirements and constraints, related links. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in distributed-cloud-storage-s3`

### AT-341: HLD: Align section headings in distributed-email-service

- id: AT-341
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-341-hld-align-section-headings-in-distributed-email-se`
- allowed files: `04-hld-projects/distributed-email-service/COMPARISON.md`; `04-hld-projects/distributed-email-service/FOLLOW-UPS.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to distributed-email-service: COMPARISON.md lacks beginner vs staff; FOLLOW-UPS.md lacks beginner vs staff, senior level, mid level, staff level. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in distributed-email-service`

### AT-342: HLD: Align section headings in distributed-lock

- id: AT-342
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-342-hld-align-section-headings-in-distributed-lock`
- allowed files: `04-hld-projects/distributed-lock/COMPARISON.md`; `04-hld-projects/distributed-lock/FOLLOW-UPS.md`; `04-hld-projects/distributed-lock/PROBLEM.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to distributed-lock: COMPARISON.md lacks beginner vs staff; FOLLOW-UPS.md lacks beginner vs staff, senior level, mid level, staff level; PROBLEM.md lacks related links. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in distributed-lock`

### AT-343: HLD: Align section headings in distributed-object-storage

- id: AT-343
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-343-hld-align-section-headings-in-distributed-object-s`
- allowed files: `04-hld-projects/distributed-object-storage/COMPARISON.md`; `04-hld-projects/distributed-object-storage/PROBLEM.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to distributed-object-storage: COMPARISON.md lacks beginner vs staff; PROBLEM.md lacks problem statement, requirements and constraints, related links. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in distributed-object-storage`

### AT-344: HLD: Align section headings in distributed-tracing

- id: AT-344
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-344-hld-align-section-headings-in-distributed-tracing`
- allowed files: `04-hld-projects/distributed-tracing/DESIGN.md`; `04-hld-projects/distributed-tracing/FOLLOW-UPS.md`; `04-hld-projects/distributed-tracing/PROBLEM.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to distributed-tracing: DESIGN.md lacks 1  requirements and constraints, 5  highlevel architecture, 4  core entities and data model, 3  api  system interface; FOLLOW-UPS.md lacks interviewer probes to prepare; PROBLEM.md lacks requirements and constraints, related links. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in distributed-tracing`

### AT-345: HLD: Align section headings in distributed-tracing-system

- id: AT-345
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-345-hld-align-section-headings-in-distributed-tracing`
- allowed files: `04-hld-projects/distributed-tracing-system/COMPARISON.md`; `04-hld-projects/distributed-tracing-system/DESIGN.md`; `04-hld-projects/distributed-tracing-system/FOLLOW-UPS.md`; `04-hld-projects/distributed-tracing-system/PROBLEM.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to distributed-tracing-system: COMPARISON.md lacks beginner vs staff; DESIGN.md lacks 1  requirements and constraints, 5  highlevel architecture, 4  core entities and data model, 3  api  system interface; FOLLOW-UPS.md lacks beginner vs staff, senior level, mid level, staff level; PROBLEM.md lacks requirements and constraints, related links. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in distributed-tracing-system`

### AT-346: HLD: Align section headings in distributed-unique-id-snowflake

- id: AT-346
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-346-hld-align-section-headings-in-distributed-unique-i`
- allowed files: `04-hld-projects/distributed-unique-id-snowflake/COMPARISON.md`; `04-hld-projects/distributed-unique-id-snowflake/DESIGN.md`; `04-hld-projects/distributed-unique-id-snowflake/FOLLOW-UPS.md`; `04-hld-projects/distributed-unique-id-snowflake/PROBLEM.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to distributed-unique-id-snowflake: COMPARISON.md lacks beginner vs staff; DESIGN.md lacks 7  tradeoffs and decisions; FOLLOW-UPS.md lacks beginner vs staff, senior level, mid level, staff level; PROBLEM.md lacks related links. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in distributed-unique-id-snowflake`

### AT-347: HLD: Align section headings in distributed-workflow-orchestrator

- id: AT-347
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-347-hld-align-section-headings-in-distributed-workflow`
- allowed files: `04-hld-projects/distributed-workflow-orchestrator/COMPARISON.md`; `04-hld-projects/distributed-workflow-orchestrator/DESIGN.md`; `04-hld-projects/distributed-workflow-orchestrator/PROBLEM.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to distributed-workflow-orchestrator: COMPARISON.md lacks beginner vs staff; DESIGN.md lacks 1  requirements and constraints, 5  highlevel architecture, 4  core entities and data model, 3  api  system interface; PROBLEM.md lacks problem statement, requirements and constraints, related links. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in distributed-workflow-orchestrator`

### AT-348: HLD: Align section headings in ecommerce-backend

- id: AT-348
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-348-hld-align-section-headings-in-ecommerce-backend`
- allowed files: `04-hld-projects/ecommerce-backend/COMPARISON.md`; `04-hld-projects/ecommerce-backend/DESIGN.md`; `04-hld-projects/ecommerce-backend/FOLLOW-UPS.md`; `04-hld-projects/ecommerce-backend/PROBLEM.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to ecommerce-backend: COMPARISON.md lacks beginner vs staff; DESIGN.md lacks 1  requirements and constraints, 5  highlevel architecture, 4  core entities and data model, 3  api  system interface; FOLLOW-UPS.md lacks beginner vs staff, senior level, mid level, staff level; PROBLEM.md lacks problem statement, requirements and constraints, related links. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in ecommerce-backend`

### AT-349: HLD: Align section headings in file-storage

- id: AT-349
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-349-hld-align-section-headings-in-file-storage`
- allowed files: `04-hld-projects/file-storage/COMPARISON.md`; `04-hld-projects/file-storage/DESIGN.md`; `04-hld-projects/file-storage/FOLLOW-UPS.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to file-storage: COMPARISON.md lacks beginner vs staff; DESIGN.md lacks 1  requirements and constraints, 5  highlevel architecture, 4  core entities and data model, 3  api  system interface; FOLLOW-UPS.md lacks beginner vs staff, senior level, mid level, staff level. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in file-storage`

### AT-350: HLD: Align section headings in google-maps

- id: AT-350
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-350-hld-align-section-headings-in-google-maps`
- allowed files: `04-hld-projects/google-maps/COMPARISON.md`; `04-hld-projects/google-maps/PROBLEM.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to google-maps: COMPARISON.md lacks beginner vs staff; PROBLEM.md lacks problem statement, requirements and constraints, related links. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in google-maps`

### AT-351: HLD: Align section headings in job-scheduler

- id: AT-351
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-351-hld-align-section-headings-in-job-scheduler`
- allowed files: `04-hld-projects/job-scheduler/FOLLOW-UPS.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to job-scheduler: FOLLOW-UPS.md lacks beginner vs staff, senior level, mid level, staff level. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in job-scheduler`

### AT-352: HLD: Align section headings in kafka-distributed-broker

- id: AT-352
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-352-hld-align-section-headings-in-kafka-distributed-br`
- allowed files: `04-hld-projects/kafka-distributed-broker/COMPARISON.md`; `04-hld-projects/kafka-distributed-broker/FOLLOW-UPS.md`; `04-hld-projects/kafka-distributed-broker/PROBLEM.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to kafka-distributed-broker: COMPARISON.md lacks beginner vs staff; FOLLOW-UPS.md lacks beginner vs staff, senior level, mid level, staff level; PROBLEM.md lacks problem statement, requirements and constraints, related links. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in kafka-distributed-broker`

### AT-353: HLD: Align section headings in key-value-store

- id: AT-353
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-353-hld-align-section-headings-in-key-value-store`
- allowed files: `04-hld-projects/key-value-store/COMPARISON.md`; `04-hld-projects/key-value-store/FOLLOW-UPS.md`; `04-hld-projects/key-value-store/PROBLEM.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to key-value-store: COMPARISON.md lacks beginner vs staff; FOLLOW-UPS.md lacks beginner vs staff, senior level, mid level, staff level; PROBLEM.md lacks problem statement, requirements and constraints, related links. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in key-value-store`

### AT-354: HLD: Align section headings in live-comments

- id: AT-354
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-354-hld-align-section-headings-in-live-comments`
- allowed files: `04-hld-projects/live-comments/DESIGN.md`; `04-hld-projects/live-comments/FOLLOW-UPS.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to live-comments: DESIGN.md lacks 1  requirements and constraints, 5  highlevel architecture, 4  core entities and data model, 3  api  system interface; FOLLOW-UPS.md lacks beginner vs staff, senior level, mid level, staff level. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in live-comments`

### AT-355: HLD: Align section headings in live-video-streaming-pipeline

- id: AT-355
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-355-hld-align-section-headings-in-live-video-streaming`
- allowed files: `04-hld-projects/live-video-streaming-pipeline/COMPARISON.md`; `04-hld-projects/live-video-streaming-pipeline/DESIGN.md`; `04-hld-projects/live-video-streaming-pipeline/PROBLEM.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to live-video-streaming-pipeline: COMPARISON.md lacks beginner vs staff; DESIGN.md lacks 1  requirements and constraints, 5  highlevel architecture, 4  core entities and data model, 3  api  system interface; PROBLEM.md lacks problem statement, requirements and constraints, related links. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in live-video-streaming-pipeline`

### AT-356: HLD: Align section headings in metrics-monitoring

- id: AT-356
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-356-hld-align-section-headings-in-metrics-monitoring`
- allowed files: `04-hld-projects/metrics-monitoring/DESIGN.md`; `04-hld-projects/metrics-monitoring/FOLLOW-UPS.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to metrics-monitoring: DESIGN.md lacks 7  tradeoffs and decisions; FOLLOW-UPS.md lacks beginner vs staff, senior level, mid level, staff level. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in metrics-monitoring`

### AT-357: HLD: Align section headings in multi-region-active-active

- id: AT-357
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-357-hld-align-section-headings-in-multi-region-active`
- allowed files: `04-hld-projects/multi-region-active-active/COMPARISON.md`; `04-hld-projects/multi-region-active-active/DESIGN.md`; `04-hld-projects/multi-region-active-active/FOLLOW-UPS.md`; `04-hld-projects/multi-region-active-active/PROBLEM.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to multi-region-active-active: COMPARISON.md lacks beginner vs staff; DESIGN.md lacks 1  requirements and constraints, 5  highlevel architecture, 4  core entities and data model, 3  api  system interface; FOLLOW-UPS.md lacks beginner vs staff, senior level, mid level, staff level; PROBLEM.md lacks problem statement, requirements and constraints, related links. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in multi-region-active-active`

### AT-358: HLD: Align section headings in nearby-friends

- id: AT-358
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-358-hld-align-section-headings-in-nearby-friends`
- allowed files: `04-hld-projects/nearby-friends/COMPARISON.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to nearby-friends: COMPARISON.md lacks beginner vs staff. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in nearby-friends`

### AT-359: HLD: Align section headings in news-feed

- id: AT-359
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-359-hld-align-section-headings-in-news-feed`
- allowed files: `04-hld-projects/news-feed/COMPARISON.md`; `04-hld-projects/news-feed/DESIGN.md`; `04-hld-projects/news-feed/FOLLOW-UPS.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to news-feed: COMPARISON.md lacks beginner vs staff; DESIGN.md lacks 1  requirements and constraints, 5  highlevel architecture, 4  core entities and data model, 3  api  system interface; FOLLOW-UPS.md lacks beginner vs staff, senior level, mid level, staff level. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in news-feed`

### AT-360: HLD: Align section headings in notification-service

- id: AT-360
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-360-hld-align-section-headings-in-notification-service`
- allowed files: `04-hld-projects/notification-service/COMPARISON.md`; `04-hld-projects/notification-service/DESIGN.md`; `04-hld-projects/notification-service/FOLLOW-UPS.md`; `04-hld-projects/notification-service/PROBLEM.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to notification-service: COMPARISON.md lacks beginner vs staff; DESIGN.md lacks 1  requirements and constraints, 5  highlevel architecture, 4  core entities and data model, 3  api  system interface; FOLLOW-UPS.md lacks beginner vs staff, senior level, mid level, staff level; PROBLEM.md lacks requirements and constraints, related links. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in notification-service`

### AT-361: HLD: Align section headings in online-auction

- id: AT-361
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-361-hld-align-section-headings-in-online-auction`
- allowed files: `04-hld-projects/online-auction/DESIGN.md`; `04-hld-projects/online-auction/FOLLOW-UPS.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to online-auction: DESIGN.md lacks 1  requirements and constraints, 5  highlevel architecture, 4  core entities and data model, 3  api  system interface; FOLLOW-UPS.md lacks beginner vs staff, senior level, mid level, staff level. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in online-auction`

### AT-362: HLD: Align section headings in pastebin

- id: AT-362
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-362-hld-align-section-headings-in-pastebin`
- allowed files: `04-hld-projects/pastebin/COMPARISON.md`; `04-hld-projects/pastebin/FOLLOW-UPS.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to pastebin: COMPARISON.md lacks beginner vs staff; FOLLOW-UPS.md lacks beginner vs staff, senior level, mid level, staff level. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in pastebin`

### AT-363: HLD: Align section headings in payment-system

- id: AT-363
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-363-hld-align-section-headings-in-payment-system`
- allowed files: `04-hld-projects/payment-system/DESIGN.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to payment-system: DESIGN.md lacks 1  requirements and constraints, 5  highlevel architecture, 4  core entities and data model, 3  api  system interface. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in payment-system`

### AT-364: HLD: Align section headings in price-tracking-service

- id: AT-364
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-364-hld-align-section-headings-in-price-tracking-servi`
- allowed files: `04-hld-projects/price-tracking-service/DESIGN.md`; `04-hld-projects/price-tracking-service/FOLLOW-UPS.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to price-tracking-service: DESIGN.md lacks 1  requirements and constraints, 5  highlevel architecture, 4  core entities and data model, 3  api  system interface; FOLLOW-UPS.md lacks beginner vs staff, senior level, mid level, staff level. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in price-tracking-service`

### AT-365: HLD: Align section headings in proximity-service-yelp

- id: AT-365
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-365-hld-align-section-headings-in-proximity-service-ye`
- allowed files: `04-hld-projects/proximity-service-yelp/FOLLOW-UPS.md`; `04-hld-projects/proximity-service-yelp/PROBLEM.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to proximity-service-yelp: FOLLOW-UPS.md lacks beginner vs staff, senior level, mid level, staff level; PROBLEM.md lacks problem statement, requirements and constraints, related links. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in proximity-service-yelp`

### AT-366: HLD: Align section headings in quick-commerce-delivery

- id: AT-366
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-366-hld-align-section-headings-in-quick-commerce-deliv`
- allowed files: `04-hld-projects/quick-commerce-delivery/COMPARISON.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to quick-commerce-delivery: COMPARISON.md lacks beginner vs staff. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in quick-commerce-delivery`

### AT-367: HLD: Align section headings in realtime-gaming-leaderboard

- id: AT-367
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-367-hld-align-section-headings-in-realtime-gaming-lead`
- allowed files: `04-hld-projects/realtime-gaming-leaderboard/COMPARISON.md`; `04-hld-projects/realtime-gaming-leaderboard/FOLLOW-UPS.md`; `04-hld-projects/realtime-gaming-leaderboard/PROBLEM.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to realtime-gaming-leaderboard: COMPARISON.md lacks beginner vs staff; FOLLOW-UPS.md lacks beginner vs staff, senior level, mid level, staff level; PROBLEM.md lacks requirements and constraints, related links. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in realtime-gaming-leaderboard`

### AT-368: HLD: Align section headings in realtime-metrics-platform

- id: AT-368
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-368-hld-align-section-headings-in-realtime-metrics-pla`
- allowed files: `04-hld-projects/realtime-metrics-platform/DESIGN.md`; `04-hld-projects/realtime-metrics-platform/PROBLEM.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to realtime-metrics-platform: DESIGN.md lacks 1  requirements and constraints, 5  highlevel architecture, 4  core entities and data model, 3  api  system interface; PROBLEM.md lacks related links. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in realtime-metrics-platform`

### AT-369: HLD: Align section headings in search-autocomplete

- id: AT-369
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-369-hld-align-section-headings-in-search-autocomplete`
- allowed files: `04-hld-projects/search-autocomplete/PROBLEM.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to search-autocomplete: PROBLEM.md lacks problem statement, requirements and constraints. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in search-autocomplete`

### AT-370: HLD: Align section headings in social-graph-engine-tao

- id: AT-370
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-370-hld-align-section-headings-in-social-graph-engine`
- allowed files: `04-hld-projects/social-graph-engine-tao/COMPARISON.md`; `04-hld-projects/social-graph-engine-tao/DESIGN.md`; `04-hld-projects/social-graph-engine-tao/FOLLOW-UPS.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to social-graph-engine-tao: COMPARISON.md lacks beginner vs staff; DESIGN.md lacks 1  requirements and constraints, 5  highlevel architecture, 4  core entities and data model, 3  api  system interface; FOLLOW-UPS.md lacks beginner vs staff, senior level, mid level, staff level. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in social-graph-engine-tao`

### AT-371: HLD: Align section headings in social-post-search

- id: AT-371
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-371-hld-align-section-headings-in-social-post-search`
- allowed files: `04-hld-projects/social-post-search/DESIGN.md`; `04-hld-projects/social-post-search/FOLLOW-UPS.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to social-post-search: DESIGN.md lacks 1  requirements and constraints, 5  highlevel architecture, 4  core entities and data model, 3  api  system interface; FOLLOW-UPS.md lacks beginner vs staff, senior level, mid level, staff level. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in social-post-search`

### AT-372: HLD: Align section headings in stock-exchange-matching-engine

- id: AT-372
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-372-hld-align-section-headings-in-stock-exchange-match`
- allowed files: `04-hld-projects/stock-exchange-matching-engine/FOLLOW-UPS.md`; `04-hld-projects/stock-exchange-matching-engine/PROBLEM.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to stock-exchange-matching-engine: FOLLOW-UPS.md lacks interviewer probes to prepare; PROBLEM.md lacks related links. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in stock-exchange-matching-engine`

### AT-373: HLD: Align section headings in ticketing-platform

- id: AT-373
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-373-hld-align-section-headings-in-ticketing-platform`
- allowed files: `04-hld-projects/ticketing-platform/COMPARISON.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to ticketing-platform: COMPARISON.md lacks beginner vs staff. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in ticketing-platform`

### AT-374: HLD: Align section headings in typeahead-autocomplete

- id: AT-374
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-374-hld-align-section-headings-in-typeahead-autocomple`
- allowed files: `04-hld-projects/typeahead-autocomplete/COMPARISON.md`; `04-hld-projects/typeahead-autocomplete/DESIGN.md`; `04-hld-projects/typeahead-autocomplete/FOLLOW-UPS.md`; `04-hld-projects/typeahead-autocomplete/PROBLEM.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to typeahead-autocomplete: COMPARISON.md lacks beginner vs staff; DESIGN.md lacks 7  tradeoffs and decisions; FOLLOW-UPS.md lacks beginner vs staff, senior level, mid level, staff level; PROBLEM.md lacks problem statement, requirements and constraints. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in typeahead-autocomplete`

### AT-375: HLD: Align section headings in unique-id-generator

- id: AT-375
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-375-hld-align-section-headings-in-unique-id-generator`
- allowed files: `04-hld-projects/unique-id-generator/COMPARISON.md`; `04-hld-projects/unique-id-generator/DESIGN.md`; `04-hld-projects/unique-id-generator/FOLLOW-UPS.md`; `04-hld-projects/unique-id-generator/PROBLEM.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to unique-id-generator: COMPARISON.md lacks beginner vs staff; DESIGN.md lacks 7  tradeoffs and decisions; FOLLOW-UPS.md lacks beginner vs staff, senior level, mid level, staff level; PROBLEM.md lacks requirements and constraints, related links. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in unique-id-generator`

### AT-376: HLD: Align section headings in url-shortener

- id: AT-376
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-376-hld-align-section-headings-in-url-shortener`
- allowed files: `04-hld-projects/url-shortener/COMPARISON.md`; `04-hld-projects/url-shortener/DESIGN.md`; `04-hld-projects/url-shortener/FOLLOW-UPS.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to url-shortener: COMPARISON.md lacks beginner vs staff; DESIGN.md lacks 1  requirements and constraints, 5  highlevel architecture, 4  core entities and data model, 3  api  system interface; FOLLOW-UPS.md lacks beginner vs staff, senior level, mid level, staff level. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in url-shortener`

### AT-377: HLD: Align section headings in video-streaming

- id: AT-377
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-377-hld-align-section-headings-in-video-streaming`
- allowed files: `04-hld-projects/video-streaming/COMPARISON.md`; `04-hld-projects/video-streaming/DESIGN.md`; `04-hld-projects/video-streaming/PROBLEM.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to video-streaming: COMPARISON.md lacks beginner vs staff; DESIGN.md lacks 1  requirements and constraints, 5  highlevel architecture, 4  core entities and data model, 3  api  system interface; PROBLEM.md lacks related links. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in video-streaming`

### AT-378: HLD: Align section headings in web-crawler

- id: AT-378
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-378-hld-align-section-headings-in-web-crawler`
- allowed files: `04-hld-projects/web-crawler/FOLLOW-UPS.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to web-crawler: FOLLOW-UPS.md lacks beginner vs staff, senior level, mid level, staff level. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in web-crawler`
