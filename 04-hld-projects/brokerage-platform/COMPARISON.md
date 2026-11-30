# Brokerage Platform — Comparison

## Brokerage vs Distributed Cache

| Concern | Brokerage | Distributed Cache |
|:----------|:------------|:--------------|
| Correctness target | Strong for order state | Eventual acceptable for many workloads |
| Core write path | Stateful workflow commands | Key-value mutations |
| Failure recovery | Reconciliation with external system | Replica repair/rebalance |

## Brokerage vs Ride Sharing

| Concern | Brokerage | Ride Sharing |
|------------|--------------|----------------|
| Realtime stream | Symbol prices and order events | Driver location and trip events |
| Hot path guarantee | Financial consistency | Assignment correctness + latency |
| External dependency | Exchange adapters | Mapping and geo services |

## Brokerage vs Video Streaming

| Concern | Brokerage | Video Streaming |
|:-------------|:---------------|:-----------------|
| Dominant load | Bidirectional realtime + command writes | Heavy read streaming and blob processing |
| Stateful workflow | Order lifecycle | Upload/transcode lifecycle |
| Consistency posture | Strong command correctness | Availability-first playback |

## Design options the DESIGN weighs

| Decision | This platform | Alternative | What separates them |
|:---------|:--------------|:------------|:--------------------|
| Market data ingestion | UDP multicast + ring buffers, 2M ticks/sec | REST/queue per tick | Standard request pipelines collapse at market-open tick rates; market data is loss-tolerant, orders are not |
| Pre-trade risk | In-memory checks with a <1ms p99 budget | Post-trade risk review | A rejected order costs nothing; an executed bad order is a regulatory event |
| Order transport | REST for commands, WebSocket for market data | One protocol for both | Commands need request/response semantics; ticks need fanout streaming |
| Client protection | Token-bucket rate limits per user (e.g. 50 orders/sec) | Unbounded algo access | A rogue algo or fat finger must be throttled before it reaches the matching path |
| Recovery truth | Reconciliation against exchange/clearing records | Local logs as final authority | The exchange is the external authority; local state that disagrees with it is wrong by definition |

## Sizing that drives the architecture

Market open is the design point, not the average: ~10K order attempts/sec (20% rejected by risk checks) and 2M ticks/sec, with "meme stock" bursts spiking 100x average. The order log alone reaches ~2.9 TB/year at 4 events per order. Everything about the split - market data on one pipeline, orders on a strict transactional path - follows from these two numbers being three orders of magnitude apart.

## What makes brokerage harder than its neighbors

The external-dependency row is the tell: ride sharing and video streaming own their truth, but a brokerage's truth is shared with exchanges and clearing houses it does not control. Local state is a claim; settlement records are the verdict. Add the regulatory frame (FINRA CAT/OATS reporting, Reg T margin, Reg NMS best execution) and co-location constraints (Carteret/Mahwah-class exchange proximity), and the design space narrows fast - most "interesting" distributed-systems options are illegal or uninspectable here.

## Regulatory frame as a design input

FINRA CAT/OATS reporting, Reg T margin rules, and Reg NMS best execution are not compliance afterthoughts: they force the append-only order-event log, the pre-trade risk placement, and the exchange-routing policy respectively. A design that bolts them on afterward rebuilds the data model.

## What NOT to borrow from the neighbors

From distributed cache: eventual consistency is never acceptable for order state, however tempting the latency. From ride sharing: geo-partitioned autonomy does not apply - the exchange is a single external authority per symbol. From video streaming: dropping stale data is fine for frames, fatal for order events; only the tick stream may shed load by design.

## Beginner vs Staff

### Beginner
- Designs the matching engine first.
### Staff
- Designs the evidence chain first: order lifecycle, pre-trade risk budget, reconciliation - and treats matching as the exchange's problem unless told otherwise.
- Sizes the pipeline for attempts (10K/sec incl. 20% risk rejections), not just successful fills, because rejection is load too.
