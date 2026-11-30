# Proximity Service - Interview Scoring Rubric

## Scoring Dimensions

| Dimension | Weight | What strong answers show |
|---|---|---|
| Problem Scoping | 15% | Explicitly defines radius boundaries (500m-20km) and clarifies read-heavy vs write-light traffic. |
| Geospatial Understanding | 35% | Clearly articulates trade-offs between Geohash, QuadTree, and 2D SQL. Chooses a mechanism that fits the scale. |
| Scale & Capacity Planning | 20% | Correctly identifies that the entire index (3.2GB) can fit in memory and models the design around this realization. |
| Edge Case Handling | 15% | Addresses boundary issues (querying neighboring geohashes) and dense vs sparse population zones. |
| API & Data Modeling | 15% | Defines clear database schemas and efficient caching mechanisms for business profiles. |


## What Weak vs Strong Looks Like per Dimension

1. **Problem Scoping (15%)**
   - Weak: "find nearby businesses."
   - Strong: fixes the radius envelope (500m-20km), the read/write asymmetry (20K search vs 200 write QPS), and <100ms P99 search as the metric that owns the design.

2. **Geospatial Understanding (35%)**
   - Weak: "use a spatial index" or raw lat/lng SQL range queries.
   - Strong: compares Geohash vs QuadTree vs PostGIS vs Elasticsearch on mechanism and scaling, picks Geohash+Redis for this workload, and explains the 9-cell search (center + 8 neighbors) with the exact-distance filter afterward.

3. **Scale & Capacity Planning (20%)**
   - Weak: sharding plans for an index that was never sized.
   - Strong: does the 3.2 GB arithmetic and realizes the ENTIRE index fits in Redis memory - the architecture re-organizes around that fact (regional replicas, not shards).

4. **Edge Case Handling (15%)**
   - Weak: ignores cell boundaries.
   - Strong: handles businesses just outside the cell (neighbor cells + exact distance), dense vs sparse zones (precision choice, dense-city hot cells at scale), and cache staleness after business updates.

5. **API & Data Modeling (15%)**
   - Weak: one endpoint, no schema.
   - Strong: `search/nearby` with lat/lng/radius/category/rating, the `geohash` indexed column, Redis Sets keyed `geohash:6_char -> business_id`, and the DB-first write path with Kafka/CDC async cache invalidation.

## Performance bands

- **Weak (1-2):** Tries to use raw SQL for 2D geospatial queries. Fails to understand the scale difference between the index and the raw profile data.
- **Okay (3-4):** Suggests Geohash or QuadTree but struggles to explain how to handle edge cases (e.g., businesses just outside the cell boundary). Overcomplicates the architecture.
- **Strong (5):** Quickly realizes the index fits in memory, selects Geohash for simple horizontal scaling in Redis, clearly explains the 9-cell search logic, and handles eventual consistency for writes seamlessly.

## Cross-links
- [Problem Statement](PROBLEM.md)
- [Design Document](DESIGN.md)

## Common Red Flags

- Raw 2D SQL `BETWEEN` on lat/lng proposed for 20K QPS.
- Single-cell lookup with no boundary handling.
- Synchronous cache updates on the write path.
- The search index sharded before anyone checks whether it fits in memory.
- Profiles fetched for every candidate before distance filtering.

## Beginner vs Staff

### Beginner
- Scores on the index choice, loses the boundary cases and the sizing insight.
### Staff
- Scores throughout and leads with the 3.2 GB index-in-memory realization, the 9-cell pattern, and the write-staleness acceptance without prompting.

