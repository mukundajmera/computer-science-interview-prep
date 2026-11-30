# Ride Sharing — Comparison

## Ride Sharing vs Ticketing Platform

| Concern | Ride Sharing | Ticketing Platform |
|---|---|---|
| Inventory model | Dynamic driver availability | Static seat inventory |
| Assignment pressure | Continuous realtime | Event-driven burst windows |
| Consistency target | Driver assignment correctness | Seat hold/booking correctness |

## Ride Sharing vs Quick Commerce Delivery

| Concern | Ride Sharing | Quick Commerce |
|:----------|:------------|:--------------|
| Routing basis | Driver proximity and ETA | Fulfillment center proximity and stock |
| Lifecycle | Trip state transitions | Order and reservation states |
| Realtime stream | Driver location | Availability and delivery status |

## Ride Sharing vs Collaborative Editor

| Concern | Ride Sharing | Collaborative Editor |
|------------|--------------|----------------|
| Realtime payload | Geolocation + status | Operations + presence |
| Conflict model | Assignment contention | Concurrent edit convergence |
| Session affinity | Geo zone and ride ID | Document ID |

## Design options the DESIGN weighs

| Decision | This platform | Alternative | What separates them |
|:---------|:--------------|:------------|:--------------------|
| Location write path | Fire-and-forget stream, <50ms ack | Transactional write per ping | 250K QPS makes synchronous writes impossible; staleness is the accepted price |
| Spatial indexing | In-memory geo index with cell-based partitioning | RDBMS GIS indexes | Read latency and write rate both rule out disk-backed spatial queries on the hot path |
| Matching correctness | Atomic assignment transaction per ride | Optimistic broadcast + cleanup | A double-dispatch is a user-facing failure, not a metrics blip; worth the stronger guarantee |
| Pricing | Zone-level async surge loop | Per-request price computation | Keeps the request path under 500ms; surge lags by one loop interval |
| Realtime delivery | 2M persistent WebSocket connections fanned out by zone/trip | Polling | Poll load at 2M clients dwarfs the entire ingest pipeline |

## Where the neighbors' patterns do NOT transfer

From ticketing: burst-window inventory tactics (queues, holds) apply to stadium-scale demand, but a static inventory model never fits - drivers are a continuously churning supply. From quick commerce: fulfillment-center proximity logic does not transfer because supply moves at road speed. From collaborative editing: convergence techniques are irrelevant - assignment cannot "merge" two winners; it must prevent the second one.

## What makes ride sharing harder than its neighbors

Two consistency regimes share one system: assignment must be strongly correct (one rider, one driver, exactly once) while location must be eventually consistent at 250K writes/sec. Designs that pick one regime for both either collapse under ingest load or double-dispatch rides. The interview is mostly about defending that split and handling where the two meet: a matched driver's slightly stale position is fine; a matched ride's slightly stale state is not.

## Cost shape

The economics are inverted vs most systems: the geo index is tiny (~100 MB for 1M drivers), so RAM is not the constraint - the constraint is connection management (2M sockets) and stream CPU. Hardware and partitioning choices follow the network/CPU bound, not the memory bound.

## The boundary case that exposes the design

A matched driver's position is two pings stale - harmless. A ride's assignment state is two versions stale - a second driver gets dispatched. Every comparison row above reduces to this: the neighbor systems can pick ONE consistency posture for their core data; ride sharing must run two at once and keep the boundary explicit.

## Beginner vs Staff

### Beginner
- Compares features with Uber.
### Staff
- Compares consistency regimes and explains exactly which data lives in each.
- Reaches the boundary case (stale position vs stale assignment) before the interviewer does.
