# Distributed Email Service - Interview Scoring Rubric

## Scoring rubric

| Dimension | Weight | Strong signal |
|---|---|---|
| **Protocol Understanding** | 20% | Clearly distinguishes between HTTP APIs for internal clients and SMTP for external federation. Justifies avoiding stateful IMAP connections for the web/mobile app. |
| **Ingestion Pipeline** | 20% | Designs an asynchronous, durable ingestion pipeline. Stores raw blobs immediately upon SMTP receipt before returning `250 OK`, deferring spam/AV checks to background workers via a message queue. |
| **Data Partitioning** | 25% | Identifies the necessity of strict `user_id` partitioning for both the metadata database (Cassandra) and the search indexes. Explains why a global search index fails at 460k QPS. |
| **Data Modeling** | 15% | Separates large blobs (attachments, raw bodies) into object storage (S3) while keeping metadata and text snippets in the fast database. Provides a workable schema. |
| **Conversation Threading** | 10% | Leverages RFC 5322 headers (`Message-ID`, `In-Reply-To`, `References`) rather than brittle subject-line parsing or complex DB locks. |
| **Trade-offs & Resilience** | 10% | Articulates failure modes (e.g., what happens if Kafka is down? Answer: Inbound SMTP workers return transient error 4xx). |


## What Weak vs Strong Looks Like per Dimension

1. **Protocol Understanding (20%)**
   - Weak: "one API for everyone" or IMAP for the web app.
   - Strong: REST/HTTP for web clients, a dedicated IMAP gateway only for third-party desktop/mobile clients, and SMTP strictly for inter-domain federation - with the reasoning (stateful IMAP connections at consumer scale are an availability trap).

2. **Ingestion Pipeline (20%)**
   - Weak: synchronous spam-check-then-store on the SMTP path.
   - Strong: inbound workers persist the raw `.eml` to S3 FIRST, return `250 OK`, then enqueue a reference to Kafka; spam/AV and threading run asynchronously. Durability is guaranteed before any processing can fail.

3. **Data Partitioning (25%)**
   - Weak: one global search index or monolithic relational store.
   - Strong: strict `user_id` partitioning for mailbox metadata (Cassandra), blobs, AND search indexes (per-user Lucene/RocksDB) - and can say why 460K inbound QPS kills the global-index design.

4. **Data Modeling (15%)**
   - Weak: attachments as DB blobs.
   - Strong: raw bodies + attachments in S3, metadata + snippets in Cassandra, references between them; folder views served under 200ms from the metadata tier alone.

5. **Conversation Threading (10%)**
   - Weak: subject-line matching ("Re: ...").
   - Strong: RFC 5322 `Message-ID` / `In-Reply-To` / `References` headers, resolved by the delivery agent without DB locks or heuristics.

6. **Trade-offs & Resilience (10%)**
   - Weak: no answer when Kafka is down.
   - Strong: inbound workers return a transient SMTP 4xx so the sending MTA retries - zero data loss is preserved by refusing to acknowledge what cannot be durably queued.

## Performance bands

- **Strong Hire (5):** Candidate drives the architecture, immediately recognizing the protocol mismatch and the scale of the inbound write path. They propose a robust async ingestion pipeline, strict user partitioning for data and search, and elegantly handle conversation threading via standard headers.
- **Hire (4):** Candidate provides a solid, scalable design with separated storage (DB vs S3) and an async pipeline, but might need minor hints regarding the search index bottlenecks or exactly how threading is accomplished.
- **Lean Hire (3):** Candidate designs a workable system but relies too heavily on synchronous operations or unpartitioned data stores (e.g., suggesting a single global Elasticsearch cluster without acknowledging the scaling pain).
- **No Hire (1-2):** Candidate attempts to build a stateful IMAP server for a billion users, stores large attachments directly in a relational database, or fails to provide a mechanism for inter-domain SMTP communication.

## Cross-links

- [PROBLEM](./PROBLEM.md)
- [DESIGN](./DESIGN.md)
- [PITFALLS](./PITFALLS.md)

## Common Red Flags

- `250 OK` returned before the message is durably persisted.
- Spam/AV filtering synchronous on the SMTP receive path.
- A single global Elasticsearch cluster for everyone's mail.
- Attachments stored in the relational/NoSQL metadata store.
- Threading by subject parsing.
- Stateful IMAP terminated in the same tier as web traffic.

## Beginner vs Staff

### Beginner
- Scores on storage separation, loses the protocol boundary and the 4xx backpressure rule.
### Staff
- Scores throughout and volunteers the zero-loss SMTP contract (persist before ack, 4xx when the queue is down) and per-user search partitioning without prompting.

