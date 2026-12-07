# LinkedIn Connection - Grading Rubric

Weighted rubric (100%) with scale descriptors.

> Related: [PROBLEM](./PROBLEM.md) · [DESIGN](./DESIGN.md) · [PITFALLS](./PITFALLS.md) · [FOLLOW-UPS](./FOLLOW-UPS.md)

---

## 1. Requirements Gathering & Scope (15%)

Evaluates how well the candidate handles requirements gathering & scope specifically for the linkedin-connection architecture.

- **Excellent (4/4)**: Flawless execution. Proactively fulfills these criteria:
  - Identifies key features: 1st/2nd/3rd degree connections, requests, recommendations.
  - Clarifies the scale: 500M+ users, high read-to-write ratio.
  - Recognizes the bidirectional nature of connections vs unidirectional followers.
  - Defines acceptable latency for showing degrees of separation.
  - Demonstrates absolute mastery of advanced requirements gathering & scope patterns. Requires zero interviewer hints to identify edge cases.

- **Good (3/4)**: Solid understanding with minor gaps. Covers the main
requirements listed above but might miss nuances. Needs slight prompting to
optimize for scale. Overall design is highly workable.

- **Fair (2/4)**: Basic completion. Misses significant edge cases or relies
heavily on interviewer hints. The approach is naive or tightly coupled,
struggling with complex trade-offs.

- **Poor (1/4)**: Significant flaws. Fails to complete core requirements.
Fundamental misunderstanding of requirements gathering & scope concepts. Design
would fail catastrophically in production.

**Interviewer Focus**: Pay close attention to how they justify their decisions
in this section. The 'why' is more important than the 'what'. Did they consider
the specific operational realities of linkedin-connection?

## 2. API Design & System Interface (15%)

Evaluates how well the candidate handles API design & system interface specifically for the linkedin-connection architecture.

- **Excellent (4/4)**: Flawless execution. Proactively fulfills these criteria:
  - Designs clear endpoints for sending/accepting/rejecting requests.
  - Includes endpoints for querying connections with cursor-based pagination.
  - Considers API payload size when returning graph data.
  - Provides bulk endpoints for importing contacts.
  - Demonstrates absolute mastery of advanced API design & system interface patterns. Requires zero interviewer hints to identify edge cases.

- **Good (3/4)**: Solid understanding with minor gaps. Covers the main
requirements listed above but might miss nuances. Needs slight prompting to
optimize for scale. Overall design is highly workable.

- **Fair (2/4)**: Basic completion. Misses significant edge cases or relies
heavily on interviewer hints. The approach is naive or tightly coupled,
struggling with complex trade-offs.

- **Poor (1/4)**: Significant flaws. Fails to complete core requirements.
Fundamental misunderstanding of API design & system interface concepts. Design
would fail catastrophically in production.

**Interviewer Focus**: Pay close attention to how they justify their decisions
in this section. The 'why' is more important than the 'what'. Did they consider
the specific operational realities of linkedin-connection?

## 3. Data Model & Storage (15%)

Evaluates how well the candidate handles data model & storage specifically for the linkedin-connection architecture.

- **Excellent (4/4)**: Flawless execution. Proactively fulfills these criteria:
  - Chooses appropriate storage for graph data (GraphDB vs. tuned NoSQL).
  - Models edge properties correctly (timestamp, status).
  - Optimizes data layout for fast adjacency list retrieval.
  - Addresses how to store and query blocked users.
  - Demonstrates absolute mastery of advanced data model & storage patterns. Requires zero interviewer hints to identify edge cases.

- **Good (3/4)**: Solid understanding with minor gaps. Covers the main
requirements listed above but might miss nuances. Needs slight prompting to
optimize for scale. Overall design is highly workable.

- **Fair (2/4)**: Basic completion. Misses significant edge cases or relies
heavily on interviewer hints. The approach is naive or tightly coupled,
struggling with complex trade-offs.

- **Poor (1/4)**: Significant flaws. Fails to complete core requirements.
Fundamental misunderstanding of data model & storage concepts. Design would fail
catastrophically in production.

**Interviewer Focus**: Pay close attention to how they justify their decisions
in this section. The 'why' is more important than the 'what'. Did they consider
the specific operational realities of linkedin-connection?

## 4. High-Level Architecture (25%)

Evaluates how well the candidate handles high-level architecture specifically for the linkedin-connection architecture.

- **Excellent (4/4)**: Flawless execution. Proactively fulfills these criteria:
  - Proposes a multi-tier architecture with caching, application servers, and graph storage.
  - Identifies the need for separate offline processing for recommendations (PYMK).
  - Includes components for load balancing and rate limiting.
  - Maps out the asynchronous flows for notifications.
  - Demonstrates absolute mastery of advanced high-level architecture patterns. Requires zero interviewer hints to identify edge cases.

- **Good (3/4)**: Solid understanding with minor gaps. Covers the main
requirements listed above but might miss nuances. Needs slight prompting to
optimize for scale. Overall design is highly workable.

- **Fair (2/4)**: Basic completion. Misses significant edge cases or relies
heavily on interviewer hints. The approach is naive or tightly coupled,
struggling with complex trade-offs.

- **Poor (1/4)**: Significant flaws. Fails to complete core requirements.
Fundamental misunderstanding of high-level architecture concepts. Design would
fail catastrophically in production.

**Interviewer Focus**: Pay close attention to how they justify their decisions
in this section. The 'why' is more important than the 'what'. Did they consider
the specific operational realities of linkedin-connection?

## 5. Deep Dive & Component Design (20%)

Evaluates how well the candidate handles deep dive & component design specifically for the linkedin-connection architecture.

- **Excellent (4/4)**: Flawless execution. Proactively fulfills these criteria:
  - Provides a concrete algorithm for finding the shortest path (Bidirectional BFS).
  - Explains exactly how to implement Set intersections in Redis for common connections.
  - Details the feed generation strategy (push vs pull vs hybrid).
  - Addresses the hot-key problem for celebrity profiles.
  - Demonstrates absolute mastery of advanced deep dive & component design patterns. Requires zero interviewer hints to identify edge cases.

- **Good (3/4)**: Solid understanding with minor gaps. Covers the main
requirements listed above but might miss nuances. Needs slight prompting to
optimize for scale. Overall design is highly workable.

- **Fair (2/4)**: Basic completion. Misses significant edge cases or relies
heavily on interviewer hints. The approach is naive or tightly coupled,
struggling with complex trade-offs.

- **Poor (1/4)**: Significant flaws. Fails to complete core requirements.
Fundamental misunderstanding of deep dive & component design concepts. Design
would fail catastrophically in production.

**Interviewer Focus**: Pay close attention to how they justify their decisions
in this section. The 'why' is more important than the 'what'. Did they consider
the specific operational realities of linkedin-connection?

## 6. Communication & Trade-offs (10%)

Evaluates how well the candidate handles communication & trade-offs specifically for the linkedin-connection architecture.

- **Excellent (4/4)**: Flawless execution. Proactively fulfills these criteria:
  - Clearly articulates why a relational database JOIN is insufficient here.
  - Discusses the trade-offs of pre-computing paths vs calculating on-the-fly.
  - Explains consistency choices (eventual consistency for feeds/search is okay).
  - Navigates interviewer constraints smoothly and adapts the architecture.
  - Demonstrates absolute mastery of advanced communication & trade-offs patterns. Requires zero interviewer hints to identify edge cases.

- **Good (3/4)**: Solid understanding with minor gaps. Covers the main
requirements listed above but might miss nuances. Needs slight prompting to
optimize for scale. Overall design is highly workable.

- **Fair (2/4)**: Basic completion. Misses significant edge cases or relies
heavily on interviewer hints. The approach is naive or tightly coupled,
struggling with complex trade-offs.

- **Poor (1/4)**: Significant flaws. Fails to complete core requirements.
Fundamental misunderstanding of communication & trade-offs concepts. Design
would fail catastrophically in production.

**Interviewer Focus**: Pay close attention to how they justify their decisions
in this section. The 'why' is more important than the 'what'. Did they consider
the specific operational realities of linkedin-connection?

---

Total Weight: 100%

This rubric is designed to provide a standardized, objective framework for
evaluating candidates on the complex task of system design. However,
interviewers must apply context. A junior candidate might score highly by
following standard patterns well, while a staff candidate is expected to invent
novel solutions to edge-case bottlenecks.

## Cross-links
- [Problem](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Design](./DESIGN.md)
- [Follow-ups](./FOLLOW-UPS.md)
- [Pitfalls](./PITFALLS.md)
- [Strong answer](./STRONG-ANSWER.md)
- [Code walkthrough](./CODE-WALKTHROUGH.md)
