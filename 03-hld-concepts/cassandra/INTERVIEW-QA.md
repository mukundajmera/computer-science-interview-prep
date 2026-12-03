# Interview Questions: Cassandra

## Basic Questions

### 1. Why Cassandra?
**Q**: When is Cassandra a strong choice?
**A**: For large write-heavy, highly available systems with key-based access patterns and horizontal scale requirements.

### 2. Partition key vs clustering key
**Q**: Explain the difference.
**A**: Partition key decides distribution across nodes; clustering key orders rows inside each partition.

## Intermediate Questions

### 3. Consistency levels
**Q**: How do you use ONE, QUORUM, ALL?
**A**: Pick per operation based on correctness risk and latency budget rather than one global setting.

### 4. Data modeling approach
**Q**: How do you model Cassandra tables?
**A**: Start from query patterns and design primary keys around those reads/writes to avoid expensive scans.

## Advanced Questions

### 5. Hot partition handling
**Q**: One partition is overloaded. What now?
**A**: Revisit partition key strategy, introduce bucketing where valid, and rebalance traffic using controlled migration.

### 6. Failure behavior under node loss
**Q**: How does Cassandra stay available?
**A**: Replica-based design with coordinator routing keeps service alive if consistency requirements can still be met.

### 7. Write path
**Q**: Why are Cassandra writes so fast?
**A**: A write is appended to the on-disk commit log for durability and inserted into an in-memory memtable; there is no read-before-write and no random I/O. When the memtable fills it flushes to an immutable SSTable, and compaction merges SSTables in the background. The trade-off is that reads may merge several SSTables, and deletes are tombstone writes that reads must skip until compaction discards them. So the write path is cheap by construction, but the cluster owes compaction headroom and repair discipline for it.

### 8. Tombstones
**Q**: What goes wrong with heavy deletes?
**A**: A delete is a tombstone, a marker write that hides the old value until compaction removes it. Under a delete-heavy workload, tombstones accumulate and every read over the affected SSTables must scan and skip them, so read latency climbs even though throughput looks fine. The mitigations are data-model changes (short-lived partitions, time bucketing), a compaction strategy that matches the shape, and monitoring tombstone counts per read. Naming tombstones unprompted is what separates operating Cassandra from reading about it.

## Common follow-ups
- How do you tune replication factor per region?
- What workload indicates compaction pressure?
- How do you test consistency behavior in failure drills?

## Red flags to avoid
- Relational thinking first, query model second.
- No partition-size guardrails.
- Hand-waving consistency choices.

## 30-second explanation
"Cassandra is a distributed wide-column database built for high write throughput and availability. I model data around query patterns using partition and clustering keys, then choose consistency levels per operation based on business risk and latency targets."
