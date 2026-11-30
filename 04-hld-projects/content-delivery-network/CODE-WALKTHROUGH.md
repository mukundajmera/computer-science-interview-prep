# Code Walkthrough: CDN Simulator (v1-basic)

This document provides a walkthrough of the `v1-basic` bounded paired-language simulator for the Content Delivery Network (CDN) implemented in both Java and Python.

## Core Implementations

The implementation simulates the hierarchical caching mechanism of a CDN, directly modeling the components highlighted in the `DESIGN.md`.

- **CustomerOrigin**: Acts as the ultimate source of truth for assets. It tracks the number of times it has been hit (`fetchCount`) to verify cache and coalescing effectiveness.
- **OriginShield**: The regional caching layer that protects the `CustomerOrigin`. It implements **Request Coalescing** to protect against the "Thundering Herd" failure invariant.
- **EdgeNode**: The local PoP (Point of Presence) that first receives user requests, caching data to provide low-latency responses.

## Exact Fixture Matching & Named Failure Invariant

Both Java and Python test suites (`CdnSimulatorTest.java` and `test_cdn_simulator.py`) implement the exact same test cases:

1. **Normal Trace** (`testNormalHit`): Verifies the standard cache-miss and subsequent cache-hit flow. The first request hits the `CustomerOrigin`, and subsequent requests are served from the `EdgeNode` cache, ensuring the origin is not queried again.
2. **Failure Trace: Thundering Herd** (`testThunderingHerdCoalescing`): Simulates 10,000 concurrent requests for an uncached or just-purged asset. By leveraging Request Coalescing in the `OriginShield`, the implementation guarantees that exactly **one** request reaches the `CustomerOrigin`, successfully protecting it while delivering the asset to all 10,000 requests.

## How the Pieces Map to the Design

- The `OriginShield`'s coalescing logic is the code-level expression of the DESIGN's coalescing requirement: hold concurrent same-asset requests, send one origin fetch, multiplex the response to all waiters.
- The `CustomerOrigin.fetchCount` counter is the verification oracle: every test asserts not just correct responses but the exact number of origin fetches, which is the metric the 2-tier hierarchy exists to minimize.
- The `EdgeNode` cache models the first tier of the hierarchy; in production terms it stands for the PoP's RAM/NVMe tiered store behind consistent hashing.

## Simplifications

To create a focused, deterministic in-memory simulation, several simplifications were made compared to a production distributed system:

- **Transport Simplification**: Network calls (HTTP/TCP) are mocked as direct synchronous in-memory method invocations. No real sockets or serialization/deserialization occur.
- **Clock Simplification**: Time-based logic, such as cache TTLs (Time-To-Live) and timeouts, are not explicitly modeled in `v1-basic`. Cache entries remain valid until explicitly overwritten or purged.
- **Security Simplification**: Auth/Authz mechanisms (API keys, signed URLs, TLS) are omitted. All requests are assumed to be valid and authorized.
- **Consistency Simplification**: The simulation assumes sequential, synchronous execution for standard fetches and uses an explicit batched `simulateConcurrentFetches` method to test coalescing deterministically without dealing with complex thread-safety, race conditions, or asynchronous locks. Eventual consistency challenges across multiple distributed Edge Nodes are abstracted into single-node sequential logic.

## What the Simulation Deliberately Omits

- **Purge fan-out**: the < 150 ms global purge path (Redis Pub/Sub tree with tombstones) is a distribution problem, not an algorithmic one; the simulator's entries are invalidated directly.
- **Range/chunk caching**: 2 MB chunk decomposition for large media is a storage-layout concern; the simulator treats assets as whole objects.
- **Routing**: Anycast/GeoDNS selection happens before any node sees a request, so there is nothing meaningful to simulate in-process.

## Reading the Tests as the Spec

The two test methods are the executable form of the design's two core invariants:

1. Caching must make repeat requests free at the origin (normal trace: `fetchCount` stays at 1 after the first fill).
2. Coalescing must make stampedes survivable (failure trace: `fetchCount` is exactly 1 even with 10,000 simultaneous misses).

When extending the simulator (v2, v3), keep both invariants green; any optimization that lets a second fetch reach the origin under the herd scenario has broken the design contract, not improved it.


## Walkthrough Order for an Interview

1. Start at the test file, not the implementation - the tests name the invariants.
2. Trace `testNormalHit`: request -> EdgeNode miss -> Shield miss -> Origin (count 1) -> fill both tiers -> second request served at the edge (count still 1).
3. Trace `testThunderingHerdCoalescing`: batch of 10,000 misses for one asset -> Shield holds the herd -> one origin fetch -> all waiters answered (count exactly 1).
4. Close with the simplification list and what a v2 would add back first (TTLs, then purge).

## Beginner vs Staff

### Beginner
- Reads the code top to bottom as a caching demo.
### Staff
- Reads the tests first, maps each assertion to a named invariant in the DESIGN, and can say which production component each simulated class stands in for.
