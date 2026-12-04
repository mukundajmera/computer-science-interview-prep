# Proximity Service - Problem Statement

## Problem Statement

Users search for businesses within a radius of a point, such as `5 km`, and expect results sorted by distance. Owners add and update their own profiles. With `200M` businesses, `20,000` search QPS and only `200` writes per second, the work is a geospatial index that answers radius queries within `P99 < 100 ms` while profile updates stay eventually consistent.

## Core User Value
Design a proximity service (similar to Yelp or Google Places) that allows users to discover nearby businesses based on their current location and provides business owners the ability to manage their profiles.

## Functional Requirements
- Search nearby places within radius R (e.g. 5km) around a given `(latitude, longitude)`.
- Add/update business profile (business owners can perform CRUD operations on their business profiles).
- Filter by category/rating.
- Users can look up detailed information for a specific business by its ID.
- Search results should be sorted by distance from the user's location.

## Non-Functional Requirements
- **Latency:** P99 < 100ms for radius search queries.
- **Scale:**
  - 100M Daily Active Users (DAU).
  - 200M total businesses registered.
  - 20,000 Search QPS.
  - 200 Write QPS.
- **Read/Write Ratio:** Read-heavy (100:1 read/write ratio).
- **Availability:** 99.99% uptime.
- **Caching:** geo-distributed caching.
- **Consistency:** Eventual consistency is acceptable for business profile updates, but searches must be fast and highly available.

## Constraints & Out of Scope
- Navigation and routing (turn-by-turn directions) are out of scope.
- We focus primarily on the geospatial indexing and retrieval mechanics.

## Users and Scope
- Searchers issue radius queries around their location and expect distance-sorted results; business owners add and update profiles, and those updates may propagate eventually.
- The system under design is the geospatial index and its read path; navigation, routing, and the broader social graph stay out.

## Example scenarios
1. **Boundary case**: a user stands 5 meters from a business that falls in the adjacent Geohash cell. Querying only the user's own cell misses it, so the read fetches the center cell plus its 8 neighbors and then filters by exact distance.
2. **Profile update**: an owner changes opening hours; the write goes through the asynchronous pipeline and the search index converges eventually - the P99 < 100 ms search path never waits on it.
3. **Sizing check**: 200M businesses at roughly 16 bytes of index entry (business ID + Geohash) is about 3.2 GB, so the entire hot index fits in one Redis node's memory; the 20,000 search QPS are served from memory, and the 100:1 read/write ratio keeps the write path trivial by comparison.

## Related Links

- [Design](./DESIGN.md)
- [Approach](./APPROACH.md)
- [Comparison](./COMPARISON.md)
- [Follow-ups](./FOLLOW-UPS.md)
- [Caching](../../03-hld-concepts/caching/)
- [Database Sharding](../../03-hld-concepts/database-sharding/)
