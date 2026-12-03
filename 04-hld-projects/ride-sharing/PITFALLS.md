# Ride Sharing — Common Interview Pitfalls

## 1. No Geospatial Indexing
Brute-force distance scans do not scale for millions of drivers.

## 2. Naive Nearest-Driver Assignment
Ignoring accept/decline loops causes fragile matching behavior.

## 3. Location and Command Path Coupling
High location-write load can starve assignment correctness path.

## 4. Missing Ride State Machine
Ad-hoc status writes allow illegal transitions.

## 5. No Driver Availability Index
Online and available states must be separated to avoid bad offers.

## 6. No Idempotency for Request/Accept
Retries can trigger duplicate trips or inconsistent ownership.

## 7. No Surge/ETA Feedback Loop
Pricing and ETA quality degrade without supply-demand and traffic updates.

## 8. Unbounded Offer Loops

Offering a ride to drivers one by one without a per-offer timeout stalls matching; each offer needs an accept/decline deadline so the 60-second match budget is spent advancing, not waiting on a silent driver.

## 9. Treating Hotspots as Global Load

A 100K+ request burst is a local event (concert egress, stadium exit), not uniform traffic. Matching and geo indexes partitioned by city/region keep one hotspot from degrading matching everywhere else.

## 10. Surge and ETA on the Location Ingestion Path

Recomputing surge or ETAs synchronously per location update couples a 10M+ updates/minute firehose to pricing correctness. Both belong on an async consumer of the location stream, with the ingestion path free to just acknowledge and store.

## 11. Driver State Without an Availability Dimension

"Online" is not "available": a driver mid-trip is online but must not receive new offers. Matching that filters only on online status sends offers the driver cannot take, wasting offer rounds against the 60-second match budget. Model availability as its own index updated on every trip-state transition, and expire stale availability entries the way stale location entries expire from the geo index after missed heartbeats.

## 12. Illegal Transitions via Ad-Hoc Writes

Letting services write ride status fields directly allows impossible jumps (e.g., REQUESTED straight to COMPLETED). A ride state machine with explicit legal transitions, enforced at the service boundary, is the only place status may change, and every transition is idempotent so a retried accept cannot fork the trip into two trips with different drivers and one very confused rider standing at the curb.

---

## Quick Self-Check

- Did I model assignment consistency strongly?
- Did I separate location ingestion from ride lifecycle?
- Did I define legal state transitions?
