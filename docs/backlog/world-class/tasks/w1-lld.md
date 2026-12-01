# W1: Heading consistency (lld)

55 tasks, first ID AT-277, last ID AT-331 (checkpoints may be interleaved). Global rules and the PR template are in [../README.md](../README.md). Each task is one branch, one commit and one PR; touch only the listed files.

### AT-277: LLD: Align section headings in ad-click-aggregator

- id: AT-277
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-277-lld-align-section-headings-in-ad-click-aggregator`
- allowed files: `02-lld-projects/ad-click-aggregator/DESIGN.md`; `02-lld-projects/ad-click-aggregator/FOLLOW-UPS.md`; `02-lld-projects/ad-click-aggregator/PROBLEM.md`; `02-lld-projects/ad-click-aggregator/RUBRIC.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to ad-click-aggregator: DESIGN.md lacks class diagram; FOLLOW-UPS.md lacks followup questions, interviewer probes to prepare, variants and extensions; PROBLEM.md lacks functional requirements, nonfunctional requirements; RUBRIC.md lacks crosslinks, performance bands. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in ad-click-aggregator`

### AT-278: LLD: Align section headings in amazon-locker

- id: AT-278
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-278-lld-align-section-headings-in-amazon-locker`
- allowed files: `02-lld-projects/amazon-locker/DESIGN.md`; `02-lld-projects/amazon-locker/FOLLOW-UPS.md`; `02-lld-projects/amazon-locker/PROBLEM.md`; `02-lld-projects/amazon-locker/RUBRIC.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to amazon-locker: DESIGN.md lacks class diagram; FOLLOW-UPS.md lacks followup questions, interviewer probes to prepare, variants and extensions; PROBLEM.md lacks functional requirements, nonfunctional requirements; RUBRIC.md lacks crosslinks, performance bands. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in amazon-locker`

### AT-279: LLD: Align section headings in api-gateway

- id: AT-279
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-279-lld-align-section-headings-in-api-gateway`
- allowed files: `02-lld-projects/api-gateway/DESIGN.md`; `02-lld-projects/api-gateway/FOLLOW-UPS.md`; `02-lld-projects/api-gateway/PROBLEM.md`; `02-lld-projects/api-gateway/RUBRIC.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to api-gateway: DESIGN.md lacks class diagram; FOLLOW-UPS.md lacks followup questions, interviewer probes to prepare, variants and extensions; PROBLEM.md lacks problem statement, functional requirements, nonfunctional requirements, version roadmap; RUBRIC.md lacks crosslinks, performance bands. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in api-gateway`

### AT-280: LLD: Align section headings in api-gateway-middleware

- id: AT-280
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-280-lld-align-section-headings-in-api-gateway-middlewa`
- allowed files: `02-lld-projects/api-gateway-middleware/DESIGN.md`; `02-lld-projects/api-gateway-middleware/FOLLOW-UPS.md`; `02-lld-projects/api-gateway-middleware/PROBLEM.md`; `02-lld-projects/api-gateway-middleware/RUBRIC.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to api-gateway-middleware: DESIGN.md lacks class diagram; FOLLOW-UPS.md lacks followup questions, interviewer probes to prepare, variants and extensions; PROBLEM.md lacks functional requirements, nonfunctional requirements, version roadmap; RUBRIC.md lacks crosslinks, performance bands. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in api-gateway-middleware`

### AT-281: LLD: Align section headings in atm-system

- id: AT-281
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-281-lld-align-section-headings-in-atm-system`
- allowed files: `02-lld-projects/atm-system/FOLLOW-UPS.md`; `02-lld-projects/atm-system/PROBLEM.md`; `02-lld-projects/atm-system/RUBRIC.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to atm-system: FOLLOW-UPS.md lacks followup questions, interviewer probes to prepare, variants and extensions; PROBLEM.md lacks version roadmap; RUBRIC.md lacks crosslinks, performance bands. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in atm-system`

### AT-282: LLD: Align section headings in car-rental

- id: AT-282
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-282-lld-align-section-headings-in-car-rental`
- allowed files: `02-lld-projects/car-rental/FOLLOW-UPS.md`; `02-lld-projects/car-rental/RUBRIC.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to car-rental: FOLLOW-UPS.md lacks followup questions, interviewer probes to prepare, variants and extensions; RUBRIC.md lacks crosslinks, performance bands. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in car-rental`

### AT-283: LLD: Align section headings in chess-game

- id: AT-283
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-283-lld-align-section-headings-in-chess-game`
- allowed files: `02-lld-projects/chess-game/FOLLOW-UPS.md`; `02-lld-projects/chess-game/RUBRIC.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to chess-game: FOLLOW-UPS.md lacks followup questions, interviewer probes to prepare, variants and extensions; RUBRIC.md lacks crosslinks, performance bands. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in chess-game`

### AT-284: LLD: Align section headings in circuit-breaker

- id: AT-284
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-284-lld-align-section-headings-in-circuit-breaker`
- allowed files: `02-lld-projects/circuit-breaker/DESIGN.md`; `02-lld-projects/circuit-breaker/FOLLOW-UPS.md`; `02-lld-projects/circuit-breaker/PROBLEM.md`; `02-lld-projects/circuit-breaker/RUBRIC.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to circuit-breaker: DESIGN.md lacks class diagram; FOLLOW-UPS.md lacks followup questions, interviewer probes to prepare, variants and extensions; PROBLEM.md lacks functional requirements, nonfunctional requirements, version roadmap; RUBRIC.md lacks crosslinks, performance bands. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in circuit-breaker`

### AT-285: LLD: Align section headings in circuit-breaker-engine

- id: AT-285
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-285-lld-align-section-headings-in-circuit-breaker-engi`
- allowed files: `02-lld-projects/circuit-breaker-engine/DESIGN.md`; `02-lld-projects/circuit-breaker-engine/FOLLOW-UPS.md`; `02-lld-projects/circuit-breaker-engine/PROBLEM.md`; `02-lld-projects/circuit-breaker-engine/RUBRIC.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to circuit-breaker-engine: DESIGN.md lacks class diagram; FOLLOW-UPS.md lacks followup questions, interviewer probes to prepare, variants and extensions; PROBLEM.md lacks problem statement, version roadmap; RUBRIC.md lacks crosslinks, performance bands. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in circuit-breaker-engine`

### AT-286: LLD: Align section headings in connect-four

- id: AT-286
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-286-lld-align-section-headings-in-connect-four`
- allowed files: `02-lld-projects/connect-four/DESIGN.md`; `02-lld-projects/connect-four/FOLLOW-UPS.md`; `02-lld-projects/connect-four/PROBLEM.md`; `02-lld-projects/connect-four/RUBRIC.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to connect-four: DESIGN.md lacks class diagram; FOLLOW-UPS.md lacks followup questions, interviewer probes to prepare, variants and extensions; PROBLEM.md lacks functional requirements, nonfunctional requirements; RUBRIC.md lacks crosslinks, performance bands. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in connect-four`

### AT-287: LLD: Align section headings in deck-of-cards

- id: AT-287
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-287-lld-align-section-headings-in-deck-of-cards`
- allowed files: `02-lld-projects/deck-of-cards/PROBLEM.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to deck-of-cards: PROBLEM.md lacks problem statement, version roadmap. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in deck-of-cards`

### AT-288: LLD: Align section headings in distributed-counter

- id: AT-288
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-288-lld-align-section-headings-in-distributed-counter`
- allowed files: `02-lld-projects/distributed-counter/DESIGN.md`; `02-lld-projects/distributed-counter/FOLLOW-UPS.md`; `02-lld-projects/distributed-counter/PROBLEM.md`; `02-lld-projects/distributed-counter/RUBRIC.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to distributed-counter: DESIGN.md lacks class diagram; FOLLOW-UPS.md lacks followup questions, interviewer probes to prepare, variants and extensions; PROBLEM.md lacks problem statement, functional requirements, nonfunctional requirements, version roadmap; RUBRIC.md lacks crosslinks, performance bands. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in distributed-counter`

### AT-289: LLD: Align section headings in dynamic-config-feature-flag

- id: AT-289
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-289-lld-align-section-headings-in-dynamic-config-featu`
- allowed files: `02-lld-projects/dynamic-config-feature-flag/DESIGN.md`; `02-lld-projects/dynamic-config-feature-flag/FOLLOW-UPS.md`; `02-lld-projects/dynamic-config-feature-flag/PROBLEM.md`; `02-lld-projects/dynamic-config-feature-flag/RUBRIC.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to dynamic-config-feature-flag: DESIGN.md lacks class diagram; FOLLOW-UPS.md lacks followup questions, interviewer probes to prepare, variants and extensions; PROBLEM.md lacks problem statement, functional requirements, nonfunctional requirements, version roadmap; RUBRIC.md lacks crosslinks, performance bands. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in dynamic-config-feature-flag`

### AT-290: LLD: Align section headings in dynamic-config-service

- id: AT-290
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-290-lld-align-section-headings-in-dynamic-config-servi`
- allowed files: `02-lld-projects/dynamic-config-service/DESIGN.md`; `02-lld-projects/dynamic-config-service/FOLLOW-UPS.md`; `02-lld-projects/dynamic-config-service/PROBLEM.md`; `02-lld-projects/dynamic-config-service/RUBRIC.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to dynamic-config-service: DESIGN.md lacks class diagram; FOLLOW-UPS.md lacks followup questions, interviewer probes to prepare, variants and extensions; PROBLEM.md lacks problem statement, functional requirements, nonfunctional requirements, version roadmap; RUBRIC.md lacks crosslinks, performance bands. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in dynamic-config-service`

### AT-291: LLD: Align section headings in elevator-system

- id: AT-291
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-291-lld-align-section-headings-in-elevator-system`
- allowed files: `02-lld-projects/elevator-system/DESIGN.md`; `02-lld-projects/elevator-system/FOLLOW-UPS.md`; `02-lld-projects/elevator-system/RUBRIC.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to elevator-system: DESIGN.md lacks class diagram; FOLLOW-UPS.md lacks followup questions, interviewer probes to prepare, variants and extensions; RUBRIC.md lacks performance bands. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in elevator-system`

### AT-292: LLD: Align section headings in event-bus-pubsub-broker

- id: AT-292
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-292-lld-align-section-headings-in-event-bus-pubsub-bro`
- allowed files: `02-lld-projects/event-bus-pubsub-broker/DESIGN.md`; `02-lld-projects/event-bus-pubsub-broker/FOLLOW-UPS.md`; `02-lld-projects/event-bus-pubsub-broker/PROBLEM.md`; `02-lld-projects/event-bus-pubsub-broker/RUBRIC.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to event-bus-pubsub-broker: DESIGN.md lacks class diagram; FOLLOW-UPS.md lacks followup questions, interviewer probes to prepare, variants and extensions; PROBLEM.md lacks problem statement, version roadmap; RUBRIC.md lacks crosslinks, performance bands. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in event-bus-pubsub-broker`

### AT-293: LLD: Align section headings in file-system

- id: AT-293
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-293-lld-align-section-headings-in-file-system`
- allowed files: `02-lld-projects/file-system/FOLLOW-UPS.md`; `02-lld-projects/file-system/RUBRIC.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to file-system: FOLLOW-UPS.md lacks followup questions, interviewer probes to prepare, variants and extensions; RUBRIC.md lacks crosslinks, performance bands. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in file-system`

### AT-294: LLD: Align section headings in finite-state-machine

- id: AT-294
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-294-lld-align-section-headings-in-finite-state-machine`
- allowed files: `02-lld-projects/finite-state-machine/PROBLEM.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to finite-state-machine: PROBLEM.md lacks problem statement, version roadmap. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in finite-state-machine`

### AT-295: LLD: Align section headings in food-delivery-platform

- id: AT-295
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-295-lld-align-section-headings-in-food-delivery-platfo`
- allowed files: `02-lld-projects/food-delivery-platform/FOLLOW-UPS.md`; `02-lld-projects/food-delivery-platform/PROBLEM.md`; `02-lld-projects/food-delivery-platform/RUBRIC.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to food-delivery-platform: FOLLOW-UPS.md lacks followup questions, interviewer probes to prepare, variants and extensions; PROBLEM.md lacks functional requirements, nonfunctional requirements, version roadmap; RUBRIC.md lacks crosslinks, performance bands. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in food-delivery-platform`

### AT-296: LLD: Align section headings in food-delivery-system

- id: AT-296
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-296-lld-align-section-headings-in-food-delivery-system`
- allowed files: `02-lld-projects/food-delivery-system/FOLLOW-UPS.md`; `02-lld-projects/food-delivery-system/PROBLEM.md`; `02-lld-projects/food-delivery-system/RUBRIC.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to food-delivery-system: FOLLOW-UPS.md lacks followup questions, interviewer probes to prepare, variants and extensions; PROBLEM.md lacks version roadmap; RUBRIC.md lacks crosslinks, performance bands. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in food-delivery-system`

### AT-297: LLD: Align section headings in hotel-management-system

- id: AT-297
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-297-lld-align-section-headings-in-hotel-management-sys`
- allowed files: `02-lld-projects/hotel-management-system/DESIGN.md`; `02-lld-projects/hotel-management-system/FOLLOW-UPS.md`; `02-lld-projects/hotel-management-system/PROBLEM.md`; `02-lld-projects/hotel-management-system/RUBRIC.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to hotel-management-system: DESIGN.md lacks class diagram; FOLLOW-UPS.md lacks followup questions, interviewer probes to prepare, variants and extensions; PROBLEM.md lacks functional requirements, nonfunctional requirements, version roadmap; RUBRIC.md lacks crosslinks, performance bands. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in hotel-management-system`

### AT-298: LLD: Align section headings in hotel-reservation

- id: AT-298
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-298-lld-align-section-headings-in-hotel-reservation`
- allowed files: `02-lld-projects/hotel-reservation/FOLLOW-UPS.md`; `02-lld-projects/hotel-reservation/PROBLEM.md`; `02-lld-projects/hotel-reservation/RUBRIC.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to hotel-reservation: FOLLOW-UPS.md lacks followup questions, interviewer probes to prepare, variants and extensions; PROBLEM.md lacks version roadmap; RUBRIC.md lacks crosslinks, performance bands. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in hotel-reservation`

### AT-299: LLD: Align section headings in in-memory-event-bus

- id: AT-299
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-299-lld-align-section-headings-in-in-memory-event-bus`
- allowed files: `02-lld-projects/in-memory-event-bus/DESIGN.md`; `02-lld-projects/in-memory-event-bus/FOLLOW-UPS.md`; `02-lld-projects/in-memory-event-bus/PROBLEM.md`; `02-lld-projects/in-memory-event-bus/RUBRIC.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to in-memory-event-bus: DESIGN.md lacks class diagram; FOLLOW-UPS.md lacks followup questions, interviewer probes to prepare, variants and extensions; PROBLEM.md lacks problem statement, version roadmap; RUBRIC.md lacks crosslinks, performance bands. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in in-memory-event-bus`

### AT-300: LLD: Align section headings in instagram-core

- id: AT-300
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-300-lld-align-section-headings-in-instagram-core`
- allowed files: `02-lld-projects/instagram-core/DESIGN.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to instagram-core: DESIGN.md lacks class diagram. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in instagram-core`

### AT-301: LLD: Align section headings in inventory-management

- id: AT-301
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-301-lld-align-section-headings-in-inventory-management`
- allowed files: `02-lld-projects/inventory-management/DESIGN.md`; `02-lld-projects/inventory-management/FOLLOW-UPS.md`; `02-lld-projects/inventory-management/RUBRIC.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to inventory-management: DESIGN.md lacks class diagram; FOLLOW-UPS.md lacks followup questions, variants and extensions; RUBRIC.md lacks crosslinks, performance bands. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in inventory-management`

### AT-302: LLD: Align section headings in job-scheduler

- id: AT-302
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-302-lld-align-section-headings-in-job-scheduler`
- allowed files: `02-lld-projects/job-scheduler/DESIGN.md`; `02-lld-projects/job-scheduler/PROBLEM.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to job-scheduler: DESIGN.md lacks class diagram; PROBLEM.md lacks functional requirements, nonfunctional requirements. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in job-scheduler`

### AT-303: LLD: Align section headings in key-value-store-lsm

- id: AT-303
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-303-lld-align-section-headings-in-key-value-store-lsm`
- allowed files: `02-lld-projects/key-value-store-lsm/DESIGN.md`; `02-lld-projects/key-value-store-lsm/FOLLOW-UPS.md`; `02-lld-projects/key-value-store-lsm/PROBLEM.md`; `02-lld-projects/key-value-store-lsm/RUBRIC.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to key-value-store-lsm: DESIGN.md lacks class diagram; FOLLOW-UPS.md lacks followup questions, interviewer probes to prepare, variants and extensions; PROBLEM.md lacks problem statement, functional requirements, nonfunctional requirements, version roadmap; RUBRIC.md lacks crosslinks, performance bands. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in key-value-store-lsm`

### AT-304: LLD: Align section headings in library-management

- id: AT-304
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-304-lld-align-section-headings-in-library-management`
- allowed files: `02-lld-projects/library-management/FOLLOW-UPS.md`; `02-lld-projects/library-management/RUBRIC.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to library-management: FOLLOW-UPS.md lacks followup questions, interviewer probes to prepare, variants and extensions; RUBRIC.md lacks crosslinks, performance bands. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in library-management`

### AT-305: LLD: Align section headings in linkedin-connection

- id: AT-305
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-305-lld-align-section-headings-in-linkedin-connection`
- allowed files: `02-lld-projects/linkedin-connection/FOLLOW-UPS.md`; `02-lld-projects/linkedin-connection/RUBRIC.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to linkedin-connection: FOLLOW-UPS.md lacks followup questions, interviewer probes to prepare, variants and extensions; RUBRIC.md lacks crosslinks, performance bands. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in linkedin-connection`

### AT-306: LLD: Align section headings in live-comments

- id: AT-306
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-306-lld-align-section-headings-in-live-comments`
- allowed files: `02-lld-projects/live-comments/DESIGN.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to live-comments: DESIGN.md lacks class diagram. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in live-comments`

### AT-307: LLD: Align section headings in logging-framework

- id: AT-307
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-307-lld-align-section-headings-in-logging-framework`
- allowed files: `02-lld-projects/logging-framework/PROBLEM.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to logging-framework: PROBLEM.md lacks problem statement, version roadmap. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in logging-framework`

### AT-308: LLD: Align section headings in lru-cache

- id: AT-308
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-308-lld-align-section-headings-in-lru-cache`
- allowed files: `02-lld-projects/lru-cache/FOLLOW-UPS.md`; `02-lld-projects/lru-cache/RUBRIC.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to lru-cache: FOLLOW-UPS.md lacks followup questions, interviewer probes to prepare, variants and extensions; RUBRIC.md lacks crosslinks, performance bands. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in lru-cache`

### AT-309: LLD: Align section headings in market-alert-engine

- id: AT-309
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-309-lld-align-section-headings-in-market-alert-engine`
- allowed files: `02-lld-projects/market-alert-engine/PROBLEM.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to market-alert-engine: PROBLEM.md lacks problem statement, functional requirements, nonfunctional requirements, version roadmap. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in market-alert-engine`

### AT-310: LLD: Align section headings in meeting-room-scheduler

- id: AT-310
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-310-lld-align-section-headings-in-meeting-room-schedul`
- allowed files: `02-lld-projects/meeting-room-scheduler/FOLLOW-UPS.md`; `02-lld-projects/meeting-room-scheduler/PROBLEM.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to meeting-room-scheduler: FOLLOW-UPS.md lacks variants and extensions; PROBLEM.md lacks problem statement, version roadmap. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in meeting-room-scheduler`

### AT-311: LLD: Align section headings in message-queue

- id: AT-311
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-311-lld-align-section-headings-in-message-queue`
- allowed files: `02-lld-projects/message-queue/DESIGN.md`; `02-lld-projects/message-queue/FOLLOW-UPS.md`; `02-lld-projects/message-queue/PROBLEM.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to message-queue: DESIGN.md lacks class diagram; FOLLOW-UPS.md lacks followup questions, interviewer probes to prepare, variants and extensions; PROBLEM.md lacks problem statement, version roadmap. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in message-queue`

### AT-312: LLD: Align section headings in movie-ticket-booking

- id: AT-312
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-312-lld-align-section-headings-in-movie-ticket-booking`
- allowed files: `02-lld-projects/movie-ticket-booking/PROBLEM.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to movie-ticket-booking: PROBLEM.md lacks functional requirements, nonfunctional requirements. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in movie-ticket-booking`

### AT-313: LLD: Align section headings in multi-policy-cache

- id: AT-313
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-313-lld-align-section-headings-in-multi-policy-cache`
- allowed files: `02-lld-projects/multi-policy-cache/DESIGN.md`; `02-lld-projects/multi-policy-cache/FOLLOW-UPS.md`; `02-lld-projects/multi-policy-cache/PROBLEM.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to multi-policy-cache: DESIGN.md lacks class diagram; FOLLOW-UPS.md lacks interviewer probes to prepare; PROBLEM.md lacks problem statement, functional requirements, nonfunctional requirements, version roadmap. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in multi-policy-cache`

### AT-314: LLD: Align section headings in notification-service

- id: AT-314
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-314-lld-align-section-headings-in-notification-service`
- allowed files: `02-lld-projects/notification-service/FOLLOW-UPS.md`; `02-lld-projects/notification-service/PROBLEM.md`; `02-lld-projects/notification-service/RUBRIC.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to notification-service: FOLLOW-UPS.md lacks followup questions, interviewer probes to prepare, variants and extensions; PROBLEM.md lacks problem statement, functional requirements, nonfunctional requirements, version roadmap; RUBRIC.md lacks crosslinks, performance bands. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in notification-service`

### AT-315: LLD: Align section headings in online-auction

- id: AT-315
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-315-lld-align-section-headings-in-online-auction`
- allowed files: `02-lld-projects/online-auction/DESIGN.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to online-auction: DESIGN.md lacks class diagram. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in online-auction`

### AT-316: LLD: Align section headings in online-code-judge

- id: AT-316
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-316-lld-align-section-headings-in-online-code-judge`
- allowed files: `02-lld-projects/online-code-judge/DESIGN.md`; `02-lld-projects/online-code-judge/FOLLOW-UPS.md`; `02-lld-projects/online-code-judge/PROBLEM.md`; `02-lld-projects/online-code-judge/RUBRIC.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to online-code-judge: DESIGN.md lacks class diagram; FOLLOW-UPS.md lacks followup questions, interviewer probes to prepare, variants and extensions; PROBLEM.md lacks problem statement, functional requirements, nonfunctional requirements, version roadmap; RUBRIC.md lacks crosslinks, performance bands. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in online-code-judge`

### AT-317: LLD: Align section headings in parking-lot

- id: AT-317
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-317-lld-align-section-headings-in-parking-lot`
- allowed files: `02-lld-projects/parking-lot/DESIGN.md`; `02-lld-projects/parking-lot/FOLLOW-UPS.md`; `02-lld-projects/parking-lot/RUBRIC.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to parking-lot: DESIGN.md lacks class diagram; FOLLOW-UPS.md lacks followup questions, interviewer probes to prepare, variants and extensions; RUBRIC.md lacks performance bands. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in parking-lot`

### AT-318: LLD: Align section headings in payment-gateway-router

- id: AT-318
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-318-lld-align-section-headings-in-payment-gateway-rout`
- allowed files: `02-lld-projects/payment-gateway-router/PROBLEM.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to payment-gateway-router: PROBLEM.md lacks problem statement, version roadmap. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in payment-gateway-router`

### AT-319: LLD: Align section headings in payment-system

- id: AT-319
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-319-lld-align-section-headings-in-payment-system`
- allowed files: `02-lld-projects/payment-system/DESIGN.md`; `02-lld-projects/payment-system/PROBLEM.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to payment-system: DESIGN.md lacks class diagram; PROBLEM.md lacks functional requirements, nonfunctional requirements. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in payment-system`

### AT-320: LLD: Align section headings in price-tracking-service

- id: AT-320
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-320-lld-align-section-headings-in-price-tracking-servi`
- allowed files: `02-lld-projects/price-tracking-service/DESIGN.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to price-tracking-service: DESIGN.md lacks class diagram. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in price-tracking-service`

### AT-321: LLD: Align section headings in rate-limiter

- id: AT-321
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-321-lld-align-section-headings-in-rate-limiter`
- allowed files: `02-lld-projects/rate-limiter/PROBLEM.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to rate-limiter: PROBLEM.md lacks functional requirements, nonfunctional requirements. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in rate-limiter`

### AT-322: LLD: Align section headings in ride-sharing-system

- id: AT-322
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-322-lld-align-section-headings-in-ride-sharing-system`
- allowed files: `02-lld-projects/ride-sharing-system/FOLLOW-UPS.md`; `02-lld-projects/ride-sharing-system/PROBLEM.md`; `02-lld-projects/ride-sharing-system/RUBRIC.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to ride-sharing-system: FOLLOW-UPS.md lacks followup questions, interviewer probes to prepare, variants and extensions; PROBLEM.md lacks version roadmap; RUBRIC.md lacks crosslinks, performance bands. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in ride-sharing-system`

### AT-323: LLD: Align section headings in rideshare-matching-engine

- id: AT-323
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-323-lld-align-section-headings-in-rideshare-matching-e`
- allowed files: `02-lld-projects/rideshare-matching-engine/DESIGN.md`; `02-lld-projects/rideshare-matching-engine/PROBLEM.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to rideshare-matching-engine: DESIGN.md lacks class diagram; PROBLEM.md lacks problem statement, functional requirements, nonfunctional requirements, version roadmap. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in rideshare-matching-engine`

### AT-324: LLD: Align section headings in social-post-search

- id: AT-324
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-324-lld-align-section-headings-in-social-post-search`
- allowed files: `02-lld-projects/social-post-search/DESIGN.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to social-post-search: DESIGN.md lacks class diagram. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in social-post-search`

### AT-325: LLD: Align section headings in task-planner

- id: AT-325
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-325-lld-align-section-headings-in-task-planner`
- allowed files: `02-lld-projects/task-planner/PROBLEM.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to task-planner: PROBLEM.md lacks problem statement, version roadmap. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in task-planner`

### AT-326: LLD: Align section headings in text-editor

- id: AT-326
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-326-lld-align-section-headings-in-text-editor`
- allowed files: `02-lld-projects/text-editor/DESIGN.md`; `02-lld-projects/text-editor/PROBLEM.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to text-editor: DESIGN.md lacks class diagram; PROBLEM.md lacks problem statement, version roadmap. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in text-editor`

### AT-327: LLD: Align section headings in tic-tac-toe

- id: AT-327
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-327-lld-align-section-headings-in-tic-tac-toe`
- allowed files: `02-lld-projects/tic-tac-toe/PROBLEM.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to tic-tac-toe: PROBLEM.md lacks version roadmap. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in tic-tac-toe`

### AT-328: LLD: Align section headings in unix-vfs

- id: AT-328
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-328-lld-align-section-headings-in-unix-vfs`
- allowed files: `02-lld-projects/unix-vfs/DESIGN.md`; `02-lld-projects/unix-vfs/PROBLEM.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to unix-vfs: DESIGN.md lacks class diagram; PROBLEM.md lacks problem statement, functional requirements, nonfunctional requirements, version roadmap. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in unix-vfs`

### AT-329: LLD: Align section headings in web-crawler

- id: AT-329
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-329-lld-align-section-headings-in-web-crawler`
- allowed files: `02-lld-projects/web-crawler/DESIGN.md`; `02-lld-projects/web-crawler/PROBLEM.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to web-crawler: DESIGN.md lacks class diagram; PROBLEM.md lacks functional requirements, nonfunctional requirements. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in web-crawler`

### AT-330: LLD: Align section headings in webhook-dispatcher

- id: AT-330
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-330-lld-align-section-headings-in-webhook-dispatcher`
- allowed files: `02-lld-projects/webhook-dispatcher/DESIGN.md`; `02-lld-projects/webhook-dispatcher/PROBLEM.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to webhook-dispatcher: DESIGN.md lacks class diagram; PROBLEM.md lacks problem statement, functional requirements, nonfunctional requirements, version roadmap. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in webhook-dispatcher`

### AT-331: LLD: Align section headings in youtube-top-k

- id: AT-331
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-331-lld-align-section-headings-in-youtube-top-k`
- allowed files: `02-lld-projects/youtube-top-k/DESIGN.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to youtube-top-k: DESIGN.md lacks class diagram. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in youtube-top-k`
