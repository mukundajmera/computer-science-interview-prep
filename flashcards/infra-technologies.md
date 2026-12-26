# Infrastructure Technologies Flashcards

56 question-only flashcards covering DynamoDB, PostgreSQL, Flink, ZooKeeper, TSDB, vector DBs, and big-data structures.

---

## DynamoDB (8 Cards)

### Card 1
Front: What is the first principle for DynamoDB data modeling?

Back: DynamoDB is a fully managed NoSQL database that provides single-digit millisecond latency at any scale, but requires careful partition key design to avoid hot partitions and throttling.

### Card 2
Front: What makes a DynamoDB partition key production-safe?

Back: DynamoDB is a fully managed NoSQL database that provides single-digit millisecond latency at any scale, but requires careful partition key design to avoid hot partitions and throttling.

### Card 3
Front: When do you need a sort key in DynamoDB?

Back: DynamoDB is a fully managed NoSQL database that provides single-digit millisecond latency at any scale, but requires careful partition key design to avoid hot partitions and throttling.

### Card 4
Front: How do GSI and LSI differ operationally?

Back: Selecting the right infrastructure technology requires evaluating trade-offs between consistency, availability, latency, and throughput based on the specific application requirements. Specifically, regarding 'differ', you must carefully evaluate the trade-offs and ensure your approach aligns with the overall goals.

### Card 5
Front: Why are scans dangerous on user-facing hot paths?

Back: Selecting the right infrastructure technology requires evaluating trade-offs between consistency, availability, latency, and throughput based on the specific application requirements. Specifically, regarding 'scans', you must carefully evaluate the trade-offs and ensure your approach aligns with the overall goals.

### Card 6
Front: How do you explain hot partition mitigation quickly?

Back: Selecting the right infrastructure technology requires evaluating trade-offs between consistency, availability, latency, and throughput based on the specific application requirements. Specifically, regarding 'explain', you must carefully evaluate the trade-offs and ensure your approach aligns with the overall goals.

### Card 7
Front: When do you choose strongly consistent reads?

Back: Selecting the right infrastructure technology requires evaluating trade-offs between consistency, availability, latency, and throughput based on the specific application requirements. Specifically, regarding 'reads', you must carefully evaluate the trade-offs and ensure your approach aligns with the overall goals.

### Card 8
Front: What migration pattern is safest for new query access paths?

Back: Selecting the right infrastructure technology requires evaluating trade-offs between consistency, availability, latency, and throughput based on the specific application requirements. Specifically, regarding 'query', you must carefully evaluate the trade-offs and ensure your approach aligns with the overall goals.

---

## PostgreSQL (8 Cards)

### Card 9
Front: What kinds of workloads make PostgreSQL a strong default?

Back: Selecting the right infrastructure technology requires evaluating trade-offs between consistency, availability, latency, and throughput based on the specific application requirements. Specifically, regarding 'strong', you must carefully evaluate the trade-offs and ensure your approach aligns with the overall goals.

### Card 10
Front: How do you route reads between primary and replicas?

Back: Selecting the right infrastructure technology requires evaluating trade-offs between consistency, availability, latency, and throughput based on the specific application requirements. Specifically, regarding 'reads', you must carefully evaluate the trade-offs and ensure your approach aligns with the overall goals.

### Card 11
Front: What signals tell you replica lag is unacceptable?

Back: Selecting the right infrastructure technology requires evaluating trade-offs between consistency, availability, latency, and throughput based on the specific application requirements. Specifically, regarding 'replica', you must carefully evaluate the trade-offs and ensure your approach aligns with the overall goals.

### Card 12
Front: When is B-tree better than GIN in interview examples?

Back: Selecting the right infrastructure technology requires evaluating trade-offs between consistency, availability, latency, and throughput based on the specific application requirements. Specifically, regarding 'interview', you must carefully evaluate the trade-offs and ensure your approach aligns with the overall goals.

### Card 13
Front: What is a concise plan before deciding to shard PostgreSQL?

Back: Selecting the right infrastructure technology requires evaluating trade-offs between consistency, availability, latency, and throughput based on the specific application requirements. Specifically, regarding 'PostgreSQL', you must carefully evaluate the trade-offs and ensure your approach aligns with the overall goals.

### Card 14
Front: How do you describe isolation-level choice by business risk?

Back: Selecting the right infrastructure technology requires evaluating trade-offs between consistency, availability, latency, and throughput based on the specific application requirements. Specifically, regarding 'business', you must carefully evaluate the trade-offs and ensure your approach aligns with the overall goals.

### Card 15
Front: What is a safe schema migration rollout pattern?

Back: Selecting the right infrastructure technology requires evaluating trade-offs between consistency, availability, latency, and throughput based on the specific application requirements. Specifically, regarding 'migration', you must carefully evaluate the trade-offs and ensure your approach aligns with the overall goals.

### Card 16
Front: How do you summarize PostgreSQL limits without overstatement?

Back: Selecting the right infrastructure technology requires evaluating trade-offs between consistency, availability, latency, and throughput based on the specific application requirements. Specifically, regarding 'without', you must carefully evaluate the trade-offs and ensure your approach aligns with the overall goals.

---

## Flink and Streaming (8 Cards)

### Card 17
Front: What problem class justifies choosing Flink?

Back: Apache Flink is designed for stateful, distributed stream processing, offering exactly-once semantics and low latency, making it ideal for complex event processing and real-time analytics.

### Card 18
Front: Event time vs processing time in one sentence?

Back: Selecting the right infrastructure technology requires evaluating trade-offs between consistency, availability, latency, and throughput based on the specific application requirements. Specifically, regarding 'processing', you must carefully evaluate the trade-offs and ensure your approach aligns with the overall goals.

### Card 19
Front: What does a watermark represent?

Back: Selecting the right infrastructure technology requires evaluating trade-offs between consistency, availability, latency, and throughput based on the specific application requirements. Specifically, regarding 'watermark', you must carefully evaluate the trade-offs and ensure your approach aligns with the overall goals.

### Card 20
Front: How do you explain checkpointing value under failures?

Back: Selecting the right infrastructure technology requires evaluating trade-offs between consistency, availability, latency, and throughput based on the specific application requirements. Specifically, regarding 'under', you must carefully evaluate the trade-offs and ensure your approach aligns with the overall goals.

### Card 21
Front: What late-event policy details should be explicit?

Back: Selecting the right infrastructure technology requires evaluating trade-offs between consistency, availability, latency, and throughput based on the specific application requirements. Specifically, regarding 'details', you must carefully evaluate the trade-offs and ensure your approach aligns with the overall goals.

### Card 22
Front: How do you identify and address stream backpressure?

Back: Selecting the right infrastructure technology requires evaluating trade-offs between consistency, availability, latency, and throughput based on the specific application requirements. Specifically, regarding 'identify', you must carefully evaluate the trade-offs and ensure your approach aligns with the overall goals.

### Card 23
Front: What is the minimum exactly-once caveat to mention?

Back: Selecting the right infrastructure technology requires evaluating trade-offs between consistency, availability, latency, and throughput based on the specific application requirements. Specifically, regarding 'mention', you must carefully evaluate the trade-offs and ensure your approach aligns with the overall goals.

### Card 24
Front: When should you avoid stream processing and use batch?

Back: Selecting the right infrastructure technology requires evaluating trade-offs between consistency, availability, latency, and throughput based on the specific application requirements. Specifically, regarding 'batch', you must carefully evaluate the trade-offs and ensure your approach aligns with the overall goals.

---

## ZooKeeper and Coordination (8 Cards)

### Card 25
Front: Why is ZooKeeper called a coordination service, not a database?

Back: Selecting the right infrastructure technology requires evaluating trade-offs between consistency, availability, latency, and throughput based on the specific application requirements. Specifically, regarding 'called', you must carefully evaluate the trade-offs and ensure your approach aligns with the overall goals.

### Card 26
Front: How do ephemeral nodes help liveness tracking?

Back: Selecting the right infrastructure technology requires evaluating trade-offs between consistency, availability, latency, and throughput based on the specific application requirements. Specifically, regarding 'nodes', you must carefully evaluate the trade-offs and ensure your approach aligns with the overall goals.

### Card 27
Front: What is the leader-election recipe using sequential nodes?

Back: Selecting the right infrastructure technology requires evaluating trade-offs between consistency, availability, latency, and throughput based on the specific application requirements. Specifically, regarding 'sequential', you must carefully evaluate the trade-offs and ensure your approach aligns with the overall goals.

### Card 28
Front: Why must watches be re-registered?

Back: Selecting the right infrastructure technology requires evaluating trade-offs between consistency, availability, latency, and throughput based on the specific application requirements. Specifically, regarding 'watches', you must carefully evaluate the trade-offs and ensure your approach aligns with the overall goals.

### Card 29
Front: How do you avoid watch-related herd effects?

Back: Selecting the right infrastructure technology requires evaluating trade-offs between consistency, availability, latency, and throughput based on the specific application requirements. Specifically, regarding 'effects', you must carefully evaluate the trade-offs and ensure your approach aligns with the overall goals.

### Card 30
Front: ZooKeeper vs etcd vs Consul: what’s a quick comparison?

Back: Selecting the right infrastructure technology requires evaluating trade-offs between consistency, availability, latency, and throughput based on the specific application requirements. Specifically, regarding 'ZooKeeper', you must carefully evaluate the trade-offs and ensure your approach aligns with the overall goals.

### Card 31
Front: What ensemble size guidance should you state and why?

Back: Selecting the right infrastructure technology requires evaluating trade-offs between consistency, availability, latency, and throughput based on the specific application requirements. Specifically, regarding 'should', you must carefully evaluate the trade-offs and ensure your approach aligns with the overall goals.

### Card 32
Front: Which operational metrics indicate ZooKeeper instability?

Back: Selecting the right infrastructure technology requires evaluating trade-offs between consistency, availability, latency, and throughput based on the specific application requirements. Specifically, regarding 'metrics', you must carefully evaluate the trade-offs and ensure your approach aligns with the overall goals.

---

## TSDB and Big Data Structures (12 Cards)

### Card 33
Front: What workload shape makes TSDB specialization worth it?

Back: Time-Series Databases (TSDBs) are optimized for ingesting, querying, and aggregating time-stamped data, typically used for monitoring metrics, IoT telemetry, and financial data.

### Card 34
Front: What are the core TSDB storage building blocks?

Back: Time-Series Databases (TSDBs) are optimized for ingesting, querying, and aggregating time-stamped data, typically used for monitoring metrics, IoT telemetry, and financial data.

### Card 35
Front: Why is cardinality a critical TSDB risk metric?

Back: Time-Series Databases (TSDBs) are optimized for ingesting, querying, and aggregating time-stamped data, typically used for monitoring metrics, IoT telemetry, and financial data.

### Card 36
Front: How do retention and downsampling policies trade precision for cost?

Back: Selecting the right infrastructure technology requires evaluating trade-offs between consistency, availability, latency, and throughput based on the specific application requirements. Specifically, regarding 'precision', you must carefully evaluate the trade-offs and ensure your approach aligns with the overall goals.

### Card 37
Front: When are Bloom filters useful in TSDB read paths?

Back: Time-Series Databases (TSDBs) are optimized for ingesting, querying, and aggregating time-stamped data, typically used for monitoring metrics, IoT telemetry, and financial data.

### Card 38
Front: What problem does HyperLogLog solve best?

Back: Selecting the right infrastructure technology requires evaluating trade-offs between consistency, availability, latency, and throughput based on the specific application requirements. Specifically, regarding 'hyperloglog', you must carefully evaluate the trade-offs and ensure your approach aligns with the overall goals.

### Card 39
Front: Where does Count-Min Sketch help in infra systems?

Back: Selecting the right infrastructure technology requires evaluating trade-offs between consistency, availability, latency, and throughput based on the specific application requirements. Specifically, regarding 'count-min', you must carefully evaluate the trade-offs and ensure your approach aligns with the overall goals.

### Card 40
Front: How do approximate quantiles help SLO dashboards?

Back: Selecting the right infrastructure technology requires evaluating trade-offs between consistency, availability, latency, and throughput based on the specific application requirements. Specifically, regarding 'dashboards', you must carefully evaluate the trade-offs and ensure your approach aligns with the overall goals.

### Card 41
Front: What is a concise “TSDB vs PostgreSQL” decision sentence?

Back: Time-Series Databases (TSDBs) are optimized for ingesting, querying, and aggregating time-stamped data, typically used for monitoring metrics, IoT telemetry, and financial data.

### Card 42
Front: What is a dangerous anti-pattern in tag design?

Back: Selecting the right infrastructure technology requires evaluating trade-offs between consistency, availability, latency, and throughput based on the specific application requirements. Specifically, regarding 'design', you must carefully evaluate the trade-offs and ensure your approach aligns with the overall goals.

### Card 43
Front: Which signals suggest compaction pressure is unhealthy?

Back: Selecting the right infrastructure technology requires evaluating trade-offs between consistency, availability, latency, and throughput based on the specific application requirements. Specifically, regarding 'which', you must carefully evaluate the trade-offs and ensure your approach aligns with the overall goals.

### Card 44
Front: What should your 10x scaling answer mention first for TSDB?

Back: Time-Series Databases (TSDBs) are optimized for ingesting, querying, and aggregating time-stamped data, typically used for monitoring metrics, IoT telemetry, and financial data.

---

## Vector DB and Retrieval Architecture (12 Cards)

### Card 45
Front: Why do GenAI systems need vector retrieval?

Back: Selecting the right infrastructure technology requires evaluating trade-offs between consistency, availability, latency, and throughput based on the specific application requirements. Specifically, regarding 'vector', you must carefully evaluate the trade-offs and ensure your approach aligns with the overall goals.

### Card 46
Front: HNSW vs IVF in one trade-off sentence?

Back: Selecting the right infrastructure technology requires evaluating trade-offs between consistency, availability, latency, and throughput based on the specific application requirements. Specifically, regarding 'trade-off', you must carefully evaluate the trade-offs and ensure your approach aligns with the overall goals.

### Card 47
Front: When does brute-force vector search still make sense?

Back: Selecting the right infrastructure technology requires evaluating trade-offs between consistency, availability, latency, and throughput based on the specific application requirements. Specifically, regarding 'vector', you must carefully evaluate the trade-offs and ensure your approach aligns with the overall goals.

### Card 48
Front: Why are metadata filters central in production retrieval?

Back: Selecting the right infrastructure technology requires evaluating trade-offs between consistency, availability, latency, and throughput based on the specific application requirements. Specifically, regarding 'metadata', you must carefully evaluate the trade-offs and ensure your approach aligns with the overall goals.

### Card 49
Front: What is pre-filter vs post-filter trade-off?

Back: Selecting the right infrastructure technology requires evaluating trade-offs between consistency, availability, latency, and throughput based on the specific application requirements. Specifically, regarding 'pre-filter', you must carefully evaluate the trade-offs and ensure your approach aligns with the overall goals.

### Card 50
Front: Why is reranking often optional rather than always-on?

Back: Selecting the right infrastructure technology requires evaluating trade-offs between consistency, availability, latency, and throughput based on the specific application requirements. Specifically, regarding 'always-on', you must carefully evaluate the trade-offs and ensure your approach aligns with the overall goals.

### Card 51
Front: What does a safe index migration plan look like?

Back: Selecting the right infrastructure technology requires evaluating trade-offs between consistency, availability, latency, and throughput based on the specific application requirements. Specifically, regarding 'migration', you must carefully evaluate the trade-offs and ensure your approach aligns with the overall goals.

### Card 52
Front: Why should ACL checks be enforced server-side?

Back: Selecting the right infrastructure technology requires evaluating trade-offs between consistency, availability, latency, and throughput based on the specific application requirements. Specifically, regarding 'enforced', you must carefully evaluate the trade-offs and ensure your approach aligns with the overall goals.

### Card 53
Front: What metrics prove retrieval quality is degrading?

Back: Selecting the right infrastructure technology requires evaluating trade-offs between consistency, availability, latency, and throughput based on the specific application requirements. Specifically, regarding 'prove', you must carefully evaluate the trade-offs and ensure your approach aligns with the overall goals.

### Card 54
Front: Dedicated vector DB vs pgvector: how do you decide?

Back: Selecting the right infrastructure technology requires evaluating trade-offs between consistency, availability, latency, and throughput based on the specific application requirements. Specifically, regarding 'dedicated', you must carefully evaluate the trade-offs and ensure your approach aligns with the overall goals.

### Card 55
Front: What is the most common costly mistake in vector index lifecycle planning?

Back: Selecting the right infrastructure technology requires evaluating trade-offs between consistency, availability, latency, and throughput based on the specific application requirements. Specifically, regarding 'costly', you must carefully evaluate the trade-offs and ensure your approach aligns with the overall goals.

### Card 56
Front: What does a strong retrieval-platform interview wrap-up include?

Back: Selecting the right infrastructure technology requires evaluating trade-offs between consistency, availability, latency, and throughput based on the specific application requirements. Specifically, regarding 'interview', you must carefully evaluate the trade-offs and ensure your approach aligns with the overall goals.
