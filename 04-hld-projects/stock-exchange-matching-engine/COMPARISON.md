# Stock Exchange Matching Engine - Comparison

Alternatives for each major decision in [DESIGN.md](./DESIGN.md). Every option named is one the DESIGN names or directly weighs; the chosen column reproduces its trade-off table.

## Architectural Approaches

| Concern | Database-Backed Matching | In-Memory Sequenced Core (LMAX) |
|---|---|---|
| **Latency** | 10ms - 50ms (Disk/Network I/O) | $< 100\text{ }\mu\text{s}$ (RAM/CPU Cache) |
| **Throughput** | Limited by DB lock contention | $100\text{K}+$ QPS per core (lock-free) |
| **Consistency** | ACID Transactions | Deterministic State Machine |
| **Failover Time** | Seconds (DB promotion) | Sub-millisecond (Hot standby) |
| **Complexity** | Low (Standard CRUD) | High (Custom ring buffers, GC tuning) |

## Data Structure Comparisons for Limit Order Book

| Structure | Insert at Price | Get Best Price | Cancel Order | Notes |
|---|---|---|---|---|
| **Array/List** | $O(N)$ | $O(N)$ | $O(N)$ | Unusable for high frequency. |
| **Max/Min Heap** | $O(\log N)$ | $O(1)$ | $O(N)$ | Fast execution, but cancellation is slow. |
| **TreeMap + HashMap** | $O(\log M)$ | $O(1)$ | $O(1)$ | Optimal. $M$ is number of price levels. HashMap provides instant cancel. |

## State Replication Strategy

| Option | Failover behavior | Coordination cost | Verdict |
|:-------|:------------------|:-------------------|:--------|
| DB replication / 2PC | Seconds of promotion; lagging replica state; double-match risk | Coordination in the critical path | Rejected |
| Active-active matching | No failover, but ordering across nodes needs consensus per match | Kills the latency budget | Rejected except at single-core throughput limits (rare) |
| Deterministic sequencer replay (chosen) | Standby is already at identical state; failover is a routing change | One sequencer (made HA via consensus), zero coordination per match | Chosen: avoids coordination overhead in the critical path |

## Order Lookup for Cancellation

| Option | Cancel cost | Memory cost | Verdict |
|:-------|:------------|:--------------|:--------|
| Scan the TreeMap | $O(N)$ per cancel - fatal when market makers cancel most orders | None extra | Rejected |
| `HashMap<Id, Node>` (chosen) | $O(1)$ | One pointer per live order | Chosen: cancellation rate demands it |

## Numeric Representation

| Option | Precision | Speed | Verdict |
|:-------|:----------|:------|:--------|
| Floating-point `double` | Rounding drift on most decimal prices | Fast but wrong | Rejected: precision loss in finance is disqualifying |
| Fixed-point `long` (chosen) | Exact to the tick (`18550` = $185.50) | Fast and exact | Chosen: never revisit (per the DESIGN) |

## Protocol Choices

| Feed | Options | Chosen | Why |
|:-----|:--------|:-------|:----|
| Order entry | REST/JSON vs binary FIX-like over persistent TCP | Binary session protocol | JSON parsing allocates and adds hundreds of microseconds; binary frames allow zero-copy into ring-buffer slots |
| Market data | TCP fan-out vs UDP multicast + replay | UDP multicast + TCP replay | Deterministic low-jitter fan-out; loss is tolerable because gaps are detected by sequence ID and repaired via snapshot/replay |

## Cross-links
- [Design](./DESIGN.md)
- [Approach](./APPROACH.md)

## Beginner vs Staff

### Beginner
- Compares options by popularity ("Kafka vs RabbitMQ for orders").
### Staff
- Compares by the constraint each option violates or satisfies - microseconds, determinism, cancellation rate - and notes the one case (single-core saturation) where the rejected active-active option returns.
