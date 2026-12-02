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

## Related Links

- [Design](./DESIGN.md)
- [Approach](./APPROACH.md)
- [Comparison](./COMPARISON.md)
- [Follow-ups](./FOLLOW-UPS.md)
- [Caching](../../03-hld-concepts/caching/)
- [Database Sharding](../../03-hld-concepts/database-sharding/)
