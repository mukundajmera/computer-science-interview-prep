# Grading Rubric

## Expected Signals
*   **Scale:** Must explicitly handle 1,000 tenants and 100M docs (typically via shared index with tenant routing). Stated scale and latency targets must be treated as budget assumptions for capacity planning, not mere benchmarks.
*   **Security:** ACL enforced correctly (single-stage pre-filtering is a must). Must explicitly guarantee cross-tenant isolation and revocation boundaries at every pipeline stage.
*   **Latency:** Explains how to meet the p95 < 500ms (caching, limited reranking scope).
*   **Retrieval:** Mentions BM25 + Vector + RRF + Cross-Encoder. Must explicitly aggregate dense/keyword scores via RRF for deterministic top-k ordering.
*   **Evaluation:** Distinguishes ACL safety from search relevance by defining independent evaluation criteria (e.g., zero false-positives for unauthorized doc retrieval vs. high nDCG for authorized retrieval).
*   **Performance Verification:** Distinguishes offline fixture success (simulations or proof sketches) from production-scale p95 evidence, explicitly acknowledging that simulations cannot validate production latency limits at the 100M document scale.

### Offline Fixture for ACL Safety
**Java:**
```java
import java.util.List;

public class AclSafetyFixture {
    public void testAclSafety() {
        DocumentSchema secretDoc = new DocumentSchema("doc1", "Secret", "tenantA", List.of("user_123"));
        String searchUserId = "user_999"; // Unauthorized user
        boolean hasAccess = secretDoc.aclList.contains(searchUserId);
        if (hasAccess) {
            throw new AssertionError("Unauthorized access allowed!");
        }
    }
}
```

**Python:**
```python
def test_acl_safety():
    secret_doc = DocumentSchema(id="doc1", content="Secret", tenant_id="tenantA", acl_list=["user_123"])
    search_user_id = "user_999"  # Unauthorized user
    has_access = search_user_id in secret_doc.acl_list
    assert not has_access, "Unauthorized access allowed!"
```

### Worked example: the latency budget

The p95 < 500 ms target separates levels when it is broken down: a candidate who allocates it (for example about 100 ms hybrid retrieval, about 50 ms cross-encoder on a truncated list, the remainder to the model call and cache lookups) can reason about what to shrink when a stage slips; one who treats 500 ms as a single number cannot. The allocation also exposes the real constraint: every millisecond given to reranking is taken from the model call, so the truncation size is a budget decision, not a quality preference. The rerank scope follows directly: the cross-encoder only sees the truncated RRF output, never the full fused list.

### What separates the bands

These lines come up in nearly every debrief for this prompt.

- **Scale:** a weak answer designs for one tenant and bolts on isolation; a strong one starts from the stated 1,000 tenants and 100M documents and derives the shared-index-with-tenant-routing shape from those numbers, including what breaks at the extremes (a tenant with millions of documents versus the long tail with hundreds).
- **Security:** a middling answer filters ACLs after retrieval; a strong one enforces single-stage in-engine filtering and names the revocation path, CDC events driving cache invalidation, with the propagation-delay window stated honestly rather than assumed away.
- **Evaluation:** a strong answer scores safety and relevance independently, because one blended metric can hide an ACL leak behind good relevance.
