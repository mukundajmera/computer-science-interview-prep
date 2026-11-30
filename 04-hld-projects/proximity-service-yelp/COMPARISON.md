# Proximity Service - Comparison of Geospatial Indexing

## Indexing Strategies

| Concern | Geohash (Redis/KV) | QuadTree (In-Memory) | PostGIS (Relational) | Elasticsearch (Lucene) |
|:----------|:------------|:--------------|:----------------|:------------------|
| **Mechanism** | 1D string prefix mapping | 2D tree subdivision | R-Tree / GiST index | BKD trees |
| **Read Latency** | Ultra-low (< 5ms) | Ultra-low (< 5ms) | Medium (10-50ms) | Low-Medium (10-30ms) |
| **Write Complexity** | Simple (String update) | Complex (Tree rebalancing) | Moderate | Moderate (Segment merges) |
| **Density Handling** | Fixed grid sizes | Dynamic grid sizes | Dynamic | Dynamic |
| **Horizontal Scaling**| Trivial (Hash by prefix) | Difficult (Custom sharding) | Difficult (DB Sharding) | Native (Index sharding) |
| **Filtering (Text)** | Poor | Poor | Excellent (SQL) | Excellent (Lucene) |
| **Best For** | Yelp, basic proximity | Uber, highly dynamic points | Enterprise GIS apps | Complex search apps |

## Key Differences & Migration Path

- **Phase 1 (Startups):** Often begin with PostGIS. It's built into PostgreSQL, handles basic scale well, and allows complex SQL joins on business metadata.
- **Phase 2 (Scale):** Move to Geohash + Redis. Once read traffic spikes and the system becomes globally distributed, caching Geohashes in Redis provides massive read throughput.
- **Phase 3 (Feature Rich):** Move to Elasticsearch. When product requirements demand complex filtering (e.g., "Find coffee shops, rated 4+, open now, within 2 miles"), Elasticsearch provides the best balance of text search and geospatial capabilities natively.

## Design options the DESIGN weighs

| Decision | This service | Alternative | What separates them |
|:---------|:-------------|:------------|:--------------------|
| Search index placement | Entire 3.2 GB geospatial index in Redis memory | Disk-backed spatial DB on the read path | The index is tiny; keeping it in memory makes the <100ms P99 target trivial |
| Cell search | Center Geohash + 8 neighbors (9-cell), then exact distance filter | Single covering cell | A single cell misses businesses across the boundary; 9-cell + exact haversine removes both false negatives and the cell-edge problem |
| Cache freshness | DB first, then Kafka/CDC async invalidation | Synchronous cache update on write | 200 write QPS vs 20K search QPS - writes can afford to be slightly stale in the cache; reads get the throughput |
| Regional layout | Geo-partitioned Redis + PostgreSQL per region | One global cluster | Queries are inherently local; partitioning by region matches the query shape and confines blast radius |
| Curve choice | Geohash prefix sets | Google S2 Hilbert cells | S2 wins for precise polygon/shape queries; for simple radius search its implementation complexity buys nothing |

## Where each strategy actually wins

Geohash+Redis wins THIS problem because the workload is read-heavy (20K search vs 200 write QPS), radius-shaped, and the index fits in memory. QuadTree wins when points churn constantly (Uber-class driver movement) because tree updates beat rewriting cells - but it shards poorly. PostGIS wins when the query needs SQL joins over business metadata at moderate scale. Elasticsearch wins when text filters and geo combine ("open now, 4+, sushi") because it fuses BKD geo with Lucene text natively.

## Read path detail

Search flow: user `(lat, lng, radius)` maps to the center Geohash at the right precision plus its 8 neighbors; Redis Set lookups return candidate business IDs; exact distances are computed and filtered by category/rating; profiles come from cache (DB on miss). Every step after the cell lookup is exact - the grid only narrows, never decides.

## The sizing insight that drives everything

200M businesses x ~16 bytes of index entry is roughly 3.2 GB. That number ends most architecture debates before they start: the whole spatial index fits in one Redis node's memory, so the design question is not "how do we shard the index" but "how do we keep it fresh and regionally close." The profile data is the large dataset, and it is only touched AFTER the candidate set is narrowed to a page of results.

## Cross-links
- [Approach](APPROACH.md)
- [Design Document](DESIGN.md)

## What changes at 10x

At 2B businesses the index is ~32 GB - still cacheable, but now sharded by Geohash prefix across Redis nodes (which Geohash's 1D prefix property makes trivial). The read path is unchanged; the write path's Kafka fan-out grows, and dense-city cells (Manhattan at lunch) become the hot-key problem of this system: fixed grid sizes mean dense regions over-fill a cell, which is where dynamic subdivision (QuadTree territory) re-enters the conversation.

## Beginner vs Staff

### Beginner
- Compares index data structures in the abstract.
### Staff
- Does the 3.2 GB arithmetic first, then lets it eliminate most of the table above.
- Names the boundary failure (businesses just outside the cell) and the 9-cell fix before being asked.
