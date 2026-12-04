# DNS

DNS maps human-readable names to network addresses, and in a system design it is a control-plane dependency that shapes latency and failover. This unit pairs the theory with a caching resolver in Java and Python that shows TTLs, round-robin answers, negative caching and health-aware failover.

## 📚 Read in this order

- [THEORY.md](./THEORY.md): record types, TTL strategy, and resolver failure points.
- [INTERVIEW-QA.md](./INTERVIEW-QA.md): interview questions with short answers.
- [Recursive resolution with caching](./diagrams/recursive-resolution-caching.mmd): the full lookup path with the cache short-circuit.

## 🧪 Code versions

Each version folder compiles and runs on its own, in `java/` and in `python/`. Tests for v2 and v3 are named `DnsResolverV2Test` and `DnsResolverV3Test` in Java, and `test_dns_resolver_v2.py` and `test_dns_resolver_v3.py` in Python.

| Version | Folder | What it adds |
|---------|--------|--------------|
| v1 | `v1-simple` | A resolver that caches an answer for its TTL and rotates through the addresses of a name (round-robin) when the cache expires. |
| v2 | `v2-extended` | Negative caching: a name with no records is remembered as a miss for a separate negative TTL (default 30 seconds), so repeated lookups stop reaching the records. The resolver also takes a clock so tests can move time without sleeping. |
| v3 | `v3-optimized` | Health-aware failover: `mark_unhealthy` (`markUnhealthy` in Java) takes an address out of rotation and drops a cached answer that points at it, and `mark_healthy` puts it back. If every address of a name is unhealthy the answer is none. |
