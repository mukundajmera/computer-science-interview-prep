# Instinct runbook: close every remaining content gap, one task at a time

This is the one file to give Instinct. It listed 116 tasks in the only safe order, and the five held-unit tasks that followed used the same rules. All of them are merged and every ceiling is 0, so there is nothing left to run; the rules stay because they are what made the pack safe. Each task file under `tasks/` is self-contained: exact input, allowed files, steps, check commands.

## The rule that prevents every conflict

**Run one task at a time. A human merges its PR. Only then start the next step from the new `main`.** Never have two task PRs open together. Because each task starts from a `main` that already contains all earlier steps, no two tasks can conflict, and every list in a task file is re-read from the live checker output on that `main`. If a task file's list and the checker disagree, the checker output wins.

The order below is fixed for these reasons:
- A (headings) and B (thin docs) edit different sections of the same docs, so B runs after A and sees the final headings.
- C (repeated paragraphs) runs after B because B's new text must not become a new repeated paragraph.
- ai-search-engine docs (step 48) run before its code tracks (step 109).
- D (tests) runs before E (tracks): a track is only complete with tests, and new tracks add their own.
- Tasks that add code under `00-theory`, `03-hld-concepts` or `06-genai-systems/00-concepts` also update `resources/executable-sample-inventory.md`. They can, because they run alone.
- F (IT-900) is last: it is the only task allowed to change `.github/workflows/repo-smoke.yml`, and it lowers each ceiling to the live count.

## Step 0: human actions before the first task

1. Merge PR 366 (code fences, quiz format), PR 367 (coding-problem headings) and PR 368 (this folder), in that order. Their workflow edits to the ceilings are removed so they do not conflict with each other or with IT-900.
2. Confirm `main` CI is green. Run `python3 -B scripts/check_repo_smoke.py` locally: exit code 0 and no FAIL line.

## Offline limits and how a step ends

- The agent may have no network. Then it commits on the task branch and writes the PR body to `/tmp/pr-body.md`; the human pushes the branch and opens the PR. Python needs `pytest` installed. The JUnit jar is usually absent, so the human runs the touched Java tests before merging every test and track step.
- If a step ends without a merged PR (the agent stopped, or the task was split), the human splits it or records an exception before the next step. Do not run IT-900 until every step is merged or an exception is written in the IT-900 PR.
- Every step runs a regression guard (check C8): the three closed checkers must read 0 and no other count may rise. That is how a mistake in one step is caught before the next.

## Held units (built in the 2026-12-11 pack)

`02-lld-projects/api-gateway-middleware` and `02-lld-projects/circuit-breaker-engine` were held docs-only because they overlap the finished `api-gateway` and `circuit-breaker` units. The owner approved building them, and IT-116 to IT-119 did: both units now have `v2-extended` and `v3-optimized` in Java and Python, merged as #774, #775, #777 and #778, and each one adds a capability the finished unit does not have. The version-tracks checker reads 0 findings and IT-120 lowered its ceiling to 0, so a unit that ships without a track now fails CI.

## Instruction to give Instinct for each step

> First update the checkout so local `main` is the merged main (human: `git fetch origin && git checkout main && git pull --ff-only`; there may be no network for the agent). Then: open `docs/backlog/instinct-tasks/RUNBOOK.md` and the task file for step N. Branch from local `main`. Do exactly what the task file says, only in its allowed files. Run every check in it and paste the real output in the PR body. Open one PR and stop. Do not start another step.

Common rules for every task are in [README.md](./README.md) ("Definition of done", "Quality bar"). Every task file repeats the commands it needs.

## Sequence


### A. Headings (docs) (steps 1 to 6)

| Step | Task | Size | What |
|---:|---|---|---|
| 1 | [IT-001](tasks/IT-001-headings-bot-detection-platform-chat-ser.md) | M | Add the missing standard headings to bot-detection-platform, chat-service, content-moderation-platform, distributed-lock |
| 2 | [IT-002](tasks/IT-002-headings-distributed-tracing-distributed.md) | M | Add the missing standard headings to distributed-tracing, distributed-tracing-system, ecommerce-backend, file-storage |
| 3 | [IT-003](tasks/IT-003-headings-key-value-store-live-comments-l.md) | M | Add the missing standard headings to key-value-store, live-comments, live-video-streaming-pipeline, news-feed |
| 4 | [IT-004](tasks/IT-004-headings-notification-service-online-auc.md) | M | Add the missing standard headings to notification-service, online-auction, realtime-metrics-platform, social-graph-engine-tao |
| 5 | [IT-005](tasks/IT-005-headings-social-post-search-unique-id-ge.md) | M | Add the missing standard headings to social-post-search, unique-id-generator, url-shortener, video-streaming |
| 6 | [IT-006](tasks/IT-006-headings-inference-serving-platform-llm-.md) | M | Add the missing standard headings to inference-serving-platform, llm-eval-benchmark-platform |

### B. Deepen thin docs (steps 7 to 45)

| Step | Task | Size | What |
|---:|---|---|---|
| 7 | [IT-007](tasks/IT-007-deepen-ad-click-aggregator-amazon-locker.md) | M | Deepen 6 thin docs in ad-click-aggregator, amazon-locker, api-gateway, atm-system |
| 8 | [IT-008](tasks/IT-008-deepen-car-rental-circuit-breaker.md) | M | Deepen 7 thin docs in car-rental, circuit-breaker, connect-four |
| 9 | [IT-009](tasks/IT-009-deepen-deck-of-cards-distributed-counter.md) | M | Deepen 6 thin docs in deck-of-cards, distributed-counter, dynamic-config-feature-flag |
| 10 | [IT-010](tasks/IT-010-deepen-dynamic-config-service-elevator-s.md) | M | Deepen 8 thin docs in dynamic-config-service, elevator-system, event-bus-pubsub-broker |
| 11 | [IT-011](tasks/IT-011-deepen-file-system-finite-state-machine.md) | M | Deepen 5 thin docs in file-system, finite-state-machine, food-delivery-platform |
| 12 | [IT-012](tasks/IT-012-deepen-food-delivery-system-hotel-manage.md) | M | Deepen 7 thin docs in food-delivery-system, hotel-management-system, hotel-reservation, in-memory-event-bus |
| 13 | [IT-013](tasks/IT-013-deepen-instagram-core-inventory-manageme.md) | M | Deepen 7 thin docs in instagram-core, inventory-management |
| 14 | [IT-014](tasks/IT-014-deepen-job-scheduler-key-value-store-lsm.md) | M | Deepen 8 thin docs in job-scheduler, key-value-store-lsm, library-management, linkedin-connection |
| 15 | [IT-015](tasks/IT-015-deepen-live-comments-logging-framework.md) | M | Deepen 6 thin docs in live-comments, logging-framework, lru-cache |
| 16 | [IT-016](tasks/IT-016-deepen-market-alert-engine-meeting-room-.md) | M | Deepen 7 thin docs in market-alert-engine, meeting-room-scheduler, message-queue |
| 17 | [IT-017](tasks/IT-017-deepen-movie-ticket-booking-multi-policy.md) | M | Deepen 7 thin docs in movie-ticket-booking, multi-policy-cache, notification-service |
| 18 | [IT-018](tasks/IT-018-deepen-online-auction-online-code-judge.md) | M | Deepen 6 thin docs in online-auction, online-code-judge |
| 19 | [IT-019](tasks/IT-019-deepen-online-shopping-cart-parking-lot.md) | M | Deepen 8 thin docs in online-shopping-cart, parking-lot, payment-gateway-router |
| 20 | [IT-020](tasks/IT-020-deepen-payment-system.md) | M | Deepen 4 thin docs in payment-system |
| 21 | [IT-021](tasks/IT-021-deepen-price-tracking-service.md) | M | Deepen 5 thin docs in price-tracking-service |
| 22 | [IT-022](tasks/IT-022-deepen-rate-limiter.md) | M | Deepen 4 thin docs in rate-limiter |
| 23 | [IT-023](tasks/IT-023-deepen-restaurant-management-ride-sharin.md) | M | Deepen 6 thin docs in restaurant-management, ride-sharing-system |
| 24 | [IT-024](tasks/IT-024-deepen-snake-and-ladder-social-post-sear.md) | M | Deepen 8 thin docs in snake-and-ladder, social-post-search |
| 25 | [IT-025](tasks/IT-025-deepen-splitwise.md) | M | Deepen 5 thin docs in splitwise |
| 26 | [IT-026](tasks/IT-026-deepen-stack-overflow-task-planner.md) | M | Deepen 7 thin docs in stack-overflow, task-planner |
| 27 | [IT-027](tasks/IT-027-deepen-text-editor-tic-tac-toe.md) | M | Deepen 6 thin docs in text-editor, tic-tac-toe |
| 28 | [IT-028](tasks/IT-028-deepen-vending-machine-web-crawler.md) | M | Deepen 8 thin docs in vending-machine, web-crawler |
| 29 | [IT-029](tasks/IT-029-deepen-webhook-dispatcher-youtube-top-k.md) | M | Deepen 8 thin docs in webhook-dispatcher, youtube-top-k, cassandra, contention-control, flink |
| 30 | [IT-030](tasks/IT-030-deepen-large-blob-handling-long-running-.md) | M | Deepen 8 thin docs in large-blob-handling, long-running-tasks, nosql-databases, relational-databases, service-discovery, sql-vs-nosql, workflow-orchestration, zookeeper |
| 31 | [IT-031](tasks/IT-031-deepen-ad-click-aggregator-api-gateway.md) | M | Deepen 7 thin docs in ad-click-aggregator, api-gateway, bot-detection-platform, bot-detection, brokerage-platform |
| 32 | [IT-032](tasks/IT-032-deepen-chat-service-collaborative-doc-ed.md) | M | Deepen 7 thin docs in chat-service, collaborative-doc-editor, content-delivery-network, content-moderation-platform |
| 33 | [IT-033](tasks/IT-033-deepen-content-moderation-digital-wallet.md) | M | Deepen 8 thin docs in content-moderation, digital-wallet, distributed-cache, distributed-cloud-storage-s3, distributed-object-storage |
| 34 | [IT-034](tasks/IT-034-deepen-distributed-tracing-system-distri.md) | M | Deepen 6 thin docs in distributed-tracing-system, distributed-tracing, distributed-unique-id-snowflake |
| 35 | [IT-035](tasks/IT-035-deepen-distributed-workflow-orchestrator.md) | M | Deepen 8 thin docs in distributed-workflow-orchestrator, ecommerce-backend, google-maps, job-scheduler, kafka-distributed-broker |
| 36 | [IT-036](tasks/IT-036-deepen-key-value-store-live-comments.md) | M | Deepen 8 thin docs in key-value-store, live-comments, live-video-streaming-pipeline, metrics-monitoring, multi-region-active-active, nearby-friends |
| 37 | [IT-037](tasks/IT-037-deepen-news-feed-online-auction.md) | M | Deepen 7 thin docs in news-feed, online-auction, payment-system, price-tracking-service, proximity-service-yelp |
| 38 | [IT-038](tasks/IT-038-deepen-quick-commerce-delivery-realtime-.md) | M | Deepen 8 thin docs in quick-commerce-delivery, realtime-gaming-leaderboard, realtime-metrics-platform |
| 39 | [IT-039](tasks/IT-039-deepen-ride-sharing-search-autocomplete.md) | M | Deepen 8 thin docs in ride-sharing, search-autocomplete, social-post-search, stock-exchange-matching-engine, ticketing-platform |
| 40 | [IT-040](tasks/IT-040-deepen-url-shortener-video-recommendatio.md) | M | Deepen 7 thin docs in url-shortener, video-recommendations, video-streaming, web-crawler, chunker-metadata-indexer |
| 41 | [IT-041](tasks/IT-041-deepen-context-window-manager-conversati.md) | M | Deepen 7 thin docs in context-window-manager, conversation-memory-store, embedding-service, evaluation-harness, prompt-builder |
| 42 | [IT-042](tasks/IT-042-deepen-retriever-ranker-semantic-embeddi.md) | M | Deepen 8 thin docs in retriever-ranker, semantic-embedding-cache, streaming-token-aggregator, tool-router, vector-store-inverted-index |
| 43 | [IT-043](tasks/IT-043-deepen-agentic-workflow-orchestrator-ai-.md) | M | Deepen 7 thin docs in agentic-workflow-orchestrator, ai-coding-copilot, document-qa-rag, fine-tuning-pipeline, llm-inference-serving-engine |
| 44 | [IT-044](tasks/IT-044-deepen-multi-tenant-enterprise-rag-recom.md) | M | Deepen 7 thin docs in multi-tenant-enterprise-rag, recommendation-feature-store, semantic-retrieval-platform |
| 45 | [IT-045](tasks/IT-045-deepen-text-to-sql-assistant.md) | M | Deepen 5 thin docs in text-to-sql-assistant |

### C. Remove repeated paragraphs (steps 46 to 48)

| Step | Task | Size | What |
|---:|---|---|---|
| 46 | [IT-046](tasks/IT-046-dedupe-ad-click-aggregator-bot-detection.md) | M | Replace 8 repeated paragraphs in ad-click-aggregator, bot-detection, brokerage-platform, collaborative-doc-editor... |
| 47 | [IT-047](tasks/IT-047-dedupe-01-llm-lld-projects-ecommerce-bac.md) | M | Replace 6 repeated paragraphs in 01-llm-lld-projects, ecommerce-backend, file-storage, lld-amazon-locker.md... |
| 48 | [IT-048](tasks/IT-048-ai-search-engine-padding.md) | L | Remove 160 repeated filler paragraphs from the ai-search-engine pack |

### D. Tests for v2/v3 tracks (steps 49 to 79)

| Step | Task | Size | What |
|---:|---|---|---|
| 49 | [IT-049](tasks/IT-049-tests-chain-of-responsibility-command.md) | M | Add tests for the v2 and v3 tracks of chain-of-responsibility, command, interpreter |
| 50 | [IT-050](tasks/IT-050-tests-iterator-mediator.md) | M | Add tests for the v2 and v3 tracks of iterator, mediator, memento |
| 51 | [IT-051](tasks/IT-051-tests-observer-state.md) | M | Add tests for the v2 and v3 tracks of observer, state, strategy |
| 52 | [IT-052](tasks/IT-052-tests-template-method-visitor.md) | M | Add tests for the v2 and v3 tracks of template-method, visitor, abstract-factory |
| 53 | [IT-053](tasks/IT-053-tests-builder-factory-method.md) | M | Add tests for the v2 and v3 tracks of builder, factory-method, prototype |
| 54 | [IT-054](tasks/IT-054-tests-singleton-adapter.md) | M | Add tests for the v2 and v3 tracks of singleton, adapter, bridge |
| 55 | [IT-055](tasks/IT-055-tests-composite-decorator.md) | M | Add tests for the v2 and v3 tracks of composite, decorator, facade |
| 56 | [IT-056](tasks/IT-056-tests-flyweight-proxy.md) | M | Add tests for the v2 and v3 tracks of flyweight, proxy |
| 57 | [IT-057](tasks/IT-057-tests-api-gateway-atm-system.md) | M | Add tests for the v2 and v3 tracks of api-gateway, atm-system, car-rental, chess-game |
| 58 | [IT-058](tasks/IT-058-tests-circuit-breaker-deck-of-cards.md) | M | Add tests for the v2 and v3 tracks of circuit-breaker, deck-of-cards, distributed-counter |
| 59 | [IT-059](tasks/IT-059-tests-elevator-system-file-system.md) | M | Add tests for the v2 and v3 tracks of elevator-system, file-system, finite-state-machine |
| 60 | [IT-060](tasks/IT-060-tests-food-delivery-platform-hotel-manag.md) | M | Add tests for the v2 and v3 tracks of food-delivery-platform, hotel-management-system, hotel-reservation |
| 61 | [IT-061](tasks/IT-061-tests-in-memory-event-bus-inventory-mana.md) | M | Add tests for the v2 and v3 tracks of in-memory-event-bus, inventory-management, key-value-store-lsm |
| 62 | [IT-062](tasks/IT-062-tests-library-management-linkedin-connec.md) | M | Add tests for the v2 and v3 tracks of library-management, linkedin-connection, lru-cache |
| 63 | [IT-063](tasks/IT-063-tests-meeting-room-scheduler-message-que.md) | M | Add tests for the v2 and v3 tracks of meeting-room-scheduler, message-queue, movie-ticket-booking, notification-service |
| 64 | [IT-064](tasks/IT-064-tests-online-code-judge-online-shopping-.md) | M | Add tests for the v2 and v3 tracks of online-code-judge, online-shopping-cart, parking-lot |
| 65 | [IT-065](tasks/IT-065-tests-price-tracking-service-rate-limite.md) | M | Add tests for the v2 and v3 tracks of price-tracking-service, rate-limiter, restaurant-management |
| 66 | [IT-066](tasks/IT-066-tests-ride-sharing-system-snake-and-ladd.md) | M | Add tests for the v2 and v3 tracks of ride-sharing-system, snake-and-ladder, splitwise |
| 67 | [IT-067](tasks/IT-067-tests-stack-overflow-text-editor.md) | M | Add tests for the v2 and v3 tracks of stack-overflow, text-editor, tic-tac-toe, unix-vfs |
| 68 | [IT-068](tasks/IT-068-tests-vending-machine.md) | M | Add tests for the v2 and v3 tracks of vending-machine |
| 69 | [IT-069](tasks/IT-069-tests-caching-cdn.md) | M | Add tests for the v2 and v3 tracks of caching, cdn, consistent-hashing |
| 70 | [IT-070](tasks/IT-070-tests-contention-control-database-replic.md) | M | Add tests for the v2 and v3 tracks of contention-control, database-replication, database-sharding |
| 71 | [IT-071](tasks/IT-071-tests-kafka-load-balancing.md) | M | Add tests for the v2 and v3 tracks of kafka, load-balancing, message-queues |
| 72 | [IT-072](tasks/IT-072-tests-microservices-communication-monito.md) | M | Add tests for the v2 and v3 tracks of microservices-communication, monitoring-observability, postgresql |
| 73 | [IT-073](tasks/IT-073-tests-rate-limiting-real-time-updates.md) | M | Add tests for the v2 and v3 tracks of rate-limiting, real-time-updates, redis |
| 74 | [IT-074](tasks/IT-074-tests-service-discovery-time-series-data.md) | M | Add tests for the v2 and v3 tracks of service-discovery, time-series-databases, workflow-orchestration |
| 75 | [IT-075](tasks/IT-075-tests-distributed-cache-ecommerce-backen.md) | M | Add tests for the v2 and v3 tracks of distributed-cache, ecommerce-backend, file-storage, live-comments |
| 76 | [IT-076](tasks/IT-076-tests-news-feed-notification-service.md) | M | Add tests for the v2 and v3 tracks of news-feed, notification-service, online-auction |
| 77 | [IT-077](tasks/IT-077-tests-quick-commerce-delivery-realtime-m.md) | M | Add tests for the v2 and v3 tracks of quick-commerce-delivery, realtime-metrics-platform, ride-sharing |
| 78 | [IT-078](tasks/IT-078-tests-social-post-search-ticketing-platf.md) | M | Add tests for the v2 and v3 tracks of social-post-search, ticketing-platform, url-shortener |
| 79 | [IT-079](tasks/IT-079-tests-video-streaming.md) | M | Add tests for the v2 and v3 tracks of video-streaming |

### E. New v2/v3 code tracks (steps 80 to 115)

| Step | Task | Size | What |
|---:|---|---|---|
| 80 | [IT-080](tasks/IT-080-tracks-api-design.md) | L | Add the missing v2 and v3 code tracks to api-design |
| 81 | [IT-081](tasks/IT-081-tracks-cap-theorem.md) | L | Add the missing v2 and v3 code tracks to cap-theorem |
| 82 | [IT-082](tasks/IT-082-tracks-cassandra.md) | L | Add the missing v2 and v3 code tracks to cassandra |
| 83 | [IT-083](tasks/IT-083-tracks-data-partitioning.md) | L | Add the missing v2 and v3 code tracks to data-partitioning |
| 84 | [IT-084](tasks/IT-084-tracks-distributed-coordination.md) | L | Add the missing v2 and v3 code tracks to distributed-coordination |
| 85 | [IT-085](tasks/IT-085-tracks-distributed-transactions.md) | L | Add the missing v2 and v3 code tracks to distributed-transactions |
| 86 | [IT-086](tasks/IT-086-tracks-dns.md) | L | Add the missing v2 and v3 code tracks to dns |
| 87 | [IT-087](tasks/IT-087-tracks-dynamodb.md) | L | Add the missing v2 and v3 code tracks to dynamodb |
| 88 | [IT-088](tasks/IT-088-tracks-elasticsearch.md) | L | Add the missing v2 and v3 code tracks to elasticsearch |
| 89 | [IT-089](tasks/IT-089-tracks-flink.md) | L | Add the missing v2 and v3 code tracks to flink |
| 90 | [IT-090](tasks/IT-090-tracks-idempotency.md) | L | Add the missing v2 and v3 code tracks to idempotency |
| 91 | [IT-091](tasks/IT-091-tracks-large-blob-handling.md) | L | Add the missing v2 and v3 code tracks to large-blob-handling |
| 92 | [IT-092](tasks/IT-092-tracks-long-running-tasks.md) | L | Add the missing v2 and v3 code tracks to long-running-tasks |
| 93 | [IT-093](tasks/IT-093-tracks-message-queue-evolution.md) | L | Add the missing v2 and v3 code tracks to message-queue-evolution |
| 94 | [IT-094](tasks/IT-094-tracks-mongodb.md) | L | Add the missing v2 and v3 code tracks to mongodb |
| 95 | [IT-095](tasks/IT-095-tracks-mysql.md) | L | Add the missing v2 and v3 code tracks to mysql |
| 96 | [IT-096](tasks/IT-096-tracks-nosql-databases.md) | L | Add the missing v2 and v3 code tracks to nosql-databases |
| 97 | [IT-097](tasks/IT-097-tracks-read-scaling.md) | L | Add the missing v2 and v3 code tracks to read-scaling |
| 98 | [IT-098](tasks/IT-098-tracks-relational-databases.md) | L | Add the missing v2 and v3 code tracks to relational-databases |
| 99 | [IT-099](tasks/IT-099-tracks-search-systems.md) | L | Add the missing v2 and v3 code tracks to search-systems |
| 100 | [IT-100](tasks/IT-100-tracks-sql-fundamentals.md) | L | Add the missing v2 and v3 code tracks to sql-fundamentals |
| 101 | [IT-101](tasks/IT-101-tracks-sql-vs-nosql.md) | L | Add the missing v2 and v3 code tracks to sql-vs-nosql |
| 102 | [IT-102](tasks/IT-102-tracks-stream-processing.md) | L | Add the missing v2 and v3 code tracks to stream-processing |
| 103 | [IT-103](tasks/IT-103-tracks-websockets.md) | L | Add the missing v2 and v3 code tracks to websockets |
| 104 | [IT-104](tasks/IT-104-tracks-write-scaling.md) | L | Add the missing v2 and v3 code tracks to write-scaling |
| 105 | [IT-105](tasks/IT-105-tracks-zookeeper.md) | L | Add the missing v2 and v3 code tracks to zookeeper |
| 106 | [IT-106](tasks/IT-106-workflow-orchestrator-java-layout.md) | S | Move the workflow-orchestrator Java versions out of java/src so the track checker sees them |
| 107 | [IT-107](tasks/IT-107-tracks-vector-databases.md) | L | Add the missing v2 and v3 code tracks to vector-databases |
| 108 | [IT-108](tasks/IT-108-tracks-examples.md) | L | Add the missing v2 and v3 code tracks to examples |
| 109 | [IT-109](tasks/IT-109-tracks-ai-search-engine.md) | L | Add the missing v2 and v3 code tracks to ai-search-engine |
| 110 | [IT-110](tasks/IT-110-tracks-fine-tuning-pipeline.md) | L | Add the missing v2 and v3 code tracks to fine-tuning-pipeline |
| 111 | [IT-111](tasks/IT-111-tracks-inference-serving-platform.md) | L | Add the missing v2 and v3 code tracks to inference-serving-platform |
| 112 | [IT-112](tasks/IT-112-tracks-llm-eval-benchmark-platform.md) | L | Add the missing v2 and v3 code tracks to llm-eval-benchmark-platform |
| 113 | [IT-113](tasks/IT-113-tracks-recommendation-feature-store.md) | L | Add the missing v2 and v3 code tracks to recommendation-feature-store |
| 114 | [IT-114](tasks/IT-114-tracks-text-to-sql-assistant.md) | L | Add the missing v2 and v3 code tracks to text-to-sql-assistant |
| 115 | [IT-115](tasks/IT-115-tracks-voice-assistant.md) | L | Add the missing v2 and v3 code tracks to voice-assistant |

### F. Lower CI ceilings (steps 116 to 116)

| Step | Task | Size | What |
|---:|---|---|---|
| 116 | [IT-900](tasks/IT-900-lower-baselines.md) | S | Lower the CI ratchet baselines to the live counts |

## After the last step

All checkers must read 0 except version tracks (8, the two held units) and thin docs (1, `02-lld-projects/api-gateway-middleware/PITFALLS.md`, held). `python3 -B scripts/check_repo_smoke.py` prints PASS on every line, and `main` CI is green.
