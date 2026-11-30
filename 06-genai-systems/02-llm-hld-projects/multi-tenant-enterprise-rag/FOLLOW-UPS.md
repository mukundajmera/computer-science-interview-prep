# Follow-Ups

1.  **How do you handle real-time ACL changes?**
    *   ACL updates can be propagated via CDC. However, caching user-to-group mappings at the edge reduces latency.
2.  **How do you handle multi-region deployments?**
    *   Deploy read-replicas of the Vector DB in different regions and route user traffic via Geo-DNS.

## Expected direction per question

1. **Real-time ACL changes**: CDC propagation is the spine; edge caching of user-to-group mappings cuts lookup latency but adds a second staleness window, which must be bounded and disclosed alongside the revocation delay.
2. **Multi-region**: read replicas behind Geo-DNS serve reads; the hard parts are replication lag interacting with revocation (a revoked doc readable in a lagging region) and keeping per-region caches within the same trust-boundary rules.

## Additional follow-ups to prepare

1. **How do you handle a user with access to very few documents?**
   - *Answer strategy*: The recall cliff cuts both ways; return the small honest result set and, if empty, say so rather than relaxing the filter. Never pad results from outside the ACL.
2. **How do you audit who saw which chunk?**
   - *Answer strategy*: Log `(tenant_id, user_id, chunk_id, timestamp)` at retrieval; the same log supports both security audits and debugging bad answers.
3. **How does ingestion handle a document whose ACLs change mid-chunking?**
   - *Answer strategy*: Chunks inherit the ACL at write time and CDC issues an update for the new ACL; version the document so stale chunk writes lose to the newer ACL state.
4. **What happens when the cross-encoder is the latency bottleneck?**
   - *Answer strategy*: Shrink the rerank set within the budget, cache rerank scores by `(query_hash, chunk_id)`, or move to a lighter reranker; each trade is measurable against the p95 SLA.

## Level expectations

- **Mid-level**: pre-filtering vs post-filtering, hybrid retrieval rationale.
- **Senior**: revocation propagation and cache trust boundaries.
- **Staff**: citation verification, region-aware revocation lag, and honest empty-result handling.

## Interviewer probes to prepare

- *Probe*: "A user loses access to a document at 10:00:00. At 10:00:02 they ask a question it answers. What does your system do?"
  - *Response*: Until CDC propagates the tombstone, the chunk may still pass the filter; that window is the revocation delay, stated as a known boundary, with propagation targets set to shrink it.
- *Probe*: "Two users in the same tenant, different departments, same query. Same cache entry?"
  - *Response*: No; the cache key includes `user_id` precisely because their ACL profiles differ.

## Questions to ask back

- "What revocation delay is acceptable to the security team?"
- "Are citations mandatory in responses, or optional?"
- "Is cross-tenant search ever legitimate (e.g., a parent org), and if so, how is it expressed in the ACL model?"

## Extension interactions

- Multi-region and revocation compose badly: a region lagging the tombstone extends the revocation window; the honest design states per-region revocation SLOs.
- Edge caching of group mappings interacts with the cache trust boundary: the query cache and the group-mapping cache have independent staleness windows, and both must be counted in the end-to-end revocation delay.
- Audit logging (follow-up 2) feeds the same CDC pipeline; it can reuse the connector infrastructure instead of adding a parallel path.

## Cross-links for deeper reading

- The APPROACH file's trust-boundary section is the baseline every answer above extends.
- The PROBLEM file's constraints explain why "just post-filter" is not an acceptable answer to any of these.
- The STRONG-ANSWER file's failure-mode section is the model for how to talk about revocation delay.

## Level calibration note

If a candidate answers every question but never mentions a staleness window or a trust boundary, the answers are technically fine and architecturally hollow; the boundary reasoning is what these follow-ups exist to surface.
