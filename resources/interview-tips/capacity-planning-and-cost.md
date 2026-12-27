# 💰 Capacity Planning & Cost Estimation Guide

Staff-level system design interviews rarely stop at QPS. Interviewers expect you to connect traffic to storage, bandwidth, instance counts, headroom, and a defensible monthly bill.

For foundational unit shortcuts and QPS conversions, review [Back-of-Envelope Estimation](../../00-theory/system-design-fundamentals/back-of-envelope.md). For project-level sizing examples, compare the [CDN Capacity Plan](../../04-hld-projects/content-delivery-network/CAPACITY.md) and the [Distributed Tracing Capacity Plan](../../04-hld-projects/distributed-tracing-system/CAPACITY.md).

---

## 🧭 6-Step Capacity-to-Cost Flow

1. **Anchor traffic from user actions:** Start with DAU and actions/user/day, divide by `86,400 s/day` for average QPS, and apply a peak burst factor (`2x`–`5x`).
2. **Project storage with overhead:** Multiply daily writes by payload size, retention window, replication factor, and index or compression adjustments.
3. **Calculate network bandwidth and monthly egress:** Convert peak QPS × payload size into Mbps/Gbps for NIC sizing, and sum monthly egress bytes for billing.
4. **Size instances with a headroom rule:** Divide peak load by each node's safe operating capacity, not its 100% ceiling, and verify `N+1` zone failover.
5. **Price each tier explicitly:** Apply clear, rounded cloud-equivalent unit prices to compute, hot storage, cold storage, egress, and load balancing.
6. **Identify the dominant cost driver:** Call out the top one or two line items and show which architectural lever moves the bill most.

### 📐 Headroom & Failover Rule
- **Stateless compute:** Target `<= 50%` CPU utilization at normal peak across 3 availability zones (AZs). If 1 AZ fails, the remaining `2/3` of nodes run at `<= 75%` load without cascading latency.
- **Stateful storage:** Keep disk utilization `<= 70%` to leave room for compaction, snapshots, and rebalancing after a node loss.

---

## 🧮 Worked Example: Event Ingestion & Query Service

This section covers Stated Assumptions and Step-by-Step Math.

### Stated Assumptions
- **Scale:** `10M` DAU; `10` write events/user/day (`100M` writes/day) and `20` reads/user/day (`200M` reads/day).
- **Peak & Payloads:** `3x` peak factor; `1 KB` (`1,000 B`) write payload; `2 KB` (`2,000 B`) read response; decimal units (`1 GB = 10^9 B`, `1 TB = 1,000 GB`, `30` days/month).
- **Retention:** `30` days hot storage (`20%` index overhead, `3x` replication); `365` days cold archive (`50%` compression, `1x` logical object copy).
- **Node Capacity & Unit Prices (illustrative):** API node (`4 vCPU`, `8 GB RAM`) sustains `1,000 QPS` max (`500 QPS` at `50%` target) at `$120/mo`; DB node (`2 TB` usable NVMe, `1.4 TB` at `70%` fill) at `$450/mo`; cold object storage at `$0.02/GB-mo`; internet egress at `$0.08/GB`; load balancers and observability at `$400/mo`.

### Step-by-Step Math
1. **Traffic:**
   - Avg writes = `100,000,000 / 86,400 = 1,157.4 QPS` (`~1,157`); Avg reads = `200,000,000 / 86,400 = 2,314.8 QPS` (`~2,315`); Total avg = `3,472.2 QPS`.
   - Peak (`3x`) = `3,472.2 × 3 = 10,416.7 QPS` (`~10,417 QPS`: `3,472.2` writes + `6,944.4` reads).
2. **Storage:**
   - Daily raw writes = `100M × 1 KB = 100 GB/day`; `30`-day raw = `3,000 GB` (`3 TB`).
   - Hot storage = `3 TB × 1.2 (index) × 3 (replicas) = 10.8 TB`.
   - Cold archive (`365` days, `50%` compressed) = `100 GB/day × 365 × 0.5 = 18,250 GB` (`18.25 TB`).
3. **Bandwidth:**
   - Avg ingress = `1,157.4 × 1 KB = 1.16 MB/s` (`9.26 Mbps`); Peak ingress (`3x`) = `3.47 MB/s` (`27.78 Mbps`).
   - Avg egress = `2,314.8 × 2 KB = 4.63 MB/s` (`37.04 Mbps`); Peak egress (`3x`) = `13.89 MB/s` (`111.11 Mbps`).
   - Monthly egress = `200M reads/day × 2 KB × 30 days = 12,000 GB/mo` (`12 TB/mo`).
4. **Instances:**
   - API nodes = `ceil(10,417 / 500) = 21` nodes (`7` per AZ). Losing 1 AZ leaves `14` nodes at `10,417 / 14 = 744 QPS/node` (`74.4%` utilization — passes).
   - DB nodes = `ceil(10.8 TB / 1.4 TB) = 8` nodes, rounded to `9` nodes (`3` per AZ for balanced `3x` replication).
5. **Monthly Cost Roll-Up:**

| Cost Layer | Sizing Basis | Unit Price | Monthly Cost | Share |
|------------|--------------|------------|--------------|-------|
| **Database Cluster** | `9` nodes (`10.8 TB` hot) | `$450/node` | `$4,050` | `48.8%` |
| **Stateless API Tier** | `21` nodes (`50%` peak target) | `$120/node` | `$2,520` | `30.4%` |
| **Internet Egress** | `12,000 GB/mo` | `$0.08/GB` | `$960` | `11.6%` |
| **LB & Observability** | Managed LBs + metrics | flat estimate | `$400` | `4.8%` |
| **Cold Object Archive** | `18,250 GB` (`365`d) | `$0.02/GB-mo` | `$365` | `4.4%` |
| **Total** | **`10M` DAU baseline** | — | **`$8,295/mo`** | **`100%`** |

**Design takeaway:** The database tier is nearly half the bill. Shrinking hot retention from `30` to `14` days cuts hot storage to `5.04 TB` (`6` nodes across 3 AZs), saving `$1,350/mo` (`16.3%` total) with minimal query impact.

---

## ⚖️ Capacity & Cost Trade-Offs

| Lever | Lower Cost Option | Higher Resilience / Speed Option | When the Choice Flips |
|-------|-------------------|----------------------------------|-----------------------|
| **Pricing Model** | `1`–`3` yr reserved/committed capacity | On-demand autoscaling | Flip to reserved once baseline load is stable for `> 6` months. |
| **Storage Tiering** | Short hot SSD window + object archive | Long hot NVMe retention | Flip to hot NVMe when `> 10%` of queries scan older data interactively. |
| **Headroom Buffer** | Tight autoscaling (`70%` target) | Static `50%` target + `N+1` AZ | Flip to static headroom when cold-start lag exceeds burst ramp time. |
| **Network Egress** | Edge caching / CDN + response compression | Direct origin reads | Flip to edge caching once egress exceeds `15%`–`20%` of monthly spend. |
| **Replication** | Single-region `3x` replication | Multi-region active-active | Flip to active-active only when RPO/RTO or global latency justifies `2x` spend. |

---

## ⚠️ Common Mistakes

- **Sizing for average QPS:** Ignoring the `3x`–`5x` peak multiplier causes brownouts during traffic bursts.
- **Designing to 100% utilization:** Running nodes near saturation leaves zero room for deploys, GC pauses, or AZ failover.
- **Forgetting replication and index amplification:** Raw payload bytes often understate real disk usage by `3x`–`5x`.
- **Ignoring egress and cross-AZ transfer:** Cross-zone chatter and public egress frequently rival compute bills in read-heavy systems.
- **Treating estimates as precision accounting:** Spending 10 minutes on exact cents instead of rounding cleanly and naming the top cost driver.

---

## 🎯 Practice Questions

1. **Q: Your API runs at 40% average CPU across 3 AZs. Is that over-provisioned?**
   **Model Answer:** Not necessarily. Check peak CPU first: if peak hits 50%–55%, losing one AZ pushes the remaining two AZs to 75%–82%. You can only safely trim baseline capacity if autoscaling reacts faster than traffic spikes or failover shifts.
2. **Q: How do you decide whether to compress payloads before writing to storage?**
   **Model Answer:** Compare CPU cost of compression against saved storage and network I/O. For text/JSON logs (often 50%–70% smaller), fast codecs like LZ4 or Zstd usually pay for themselves immediately; for already compressed media, skip it.
3. **Q: What changes in the worked example if read-to-write ratio jumps from 2:1 to 20:1?**
   **Model Answer:** Read QPS and egress grow 10x (`120 TB/mo`, `$9,600/mo` egress alone), making egress and read compute the dominant costs. Adding a CDN or read-through cache with an 80%+ hit rate becomes the highest-leverage optimization.
4. **Q: Why separate hot storage from cold archive in cost models?**
   **Model Answer:** Hot NVMe database storage costs roughly 10x–20x more per GB than object storage once replication and compute coupling are included. Tiering aligns hardware spend with actual access frequency.
5. **Q: How do you present cost uncertainty to an interviewer?**
   **Model Answer:** State your unit assumptions explicitly, highlight the single most uncertain input (like cache hit ratio or retention), and show the sensitivity range (e.g., "if hit rate drops from 90% to 70%, origin load triples").
