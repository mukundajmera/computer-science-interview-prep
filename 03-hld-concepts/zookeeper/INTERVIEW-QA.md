# Interview Questions: ZooKeeper

## Basic Questions

### 1. What problem does ZooKeeper solve?
**A**: It solves distributed coordination: leader election, membership, locks, config distribution, and naming.

### 2. What is a znode?
**A**: A small metadata node in ZooKeeper's hierarchical namespace, available as persistent, ephemeral, or sequential.

### 3. Why are ephemeral nodes useful?
**A**: They automatically disappear on session loss, making liveness tracking straightforward.

## Intermediate Questions

### 4. How does leader election work with ZooKeeper?
**A**: Participants create ephemeral-sequential nodes; lowest sequence is leader; others watch predecessor and re-evaluate when it disappears.

### 5. What is a watch, and what is the common mistake?
**A**: A watch is a one-time notification. Common mistake: forgetting to re-register after an event.

### 6. How do reads and writes behave?
**A**: Writes go through leader and quorum commit; reads can come from followers and may be stale unless client sync behavior is used.

## Advanced Questions

### 7. ZooKeeper vs etcd vs Consul?
**A**: ZooKeeper is mature and recipe-rich; etcd is simpler and cloud-native; Consul adds discovery/health tooling and richer service features.

### 8. How do you avoid herd effects in lock/election patterns?
**A**: Watch only the immediate predecessor znode instead of watching the root path.

### 9. What failure metrics matter most?
**A**: Session expiration rate, leader re-election frequency, write latency, outstanding requests, and ensemble quorum health.

### 10. Why are ensembles odd-sized?
**A**: Because quorum, not node count, is what matters. A 3-node ensemble needs 2 votes and survives 1 loss; a 4-node ensemble needs 3 votes and still survives only 1 loss, so the fourth node adds failure surface without adding tolerance. Going to 5 nodes raises tolerance to 2 losses while still needing 3 votes. The arithmetic to carry: tolerance is (N - 1) / 2 for odd N, and even N wastes a node. This is why 3 and 5 are the standard answers and 4 is a red flag.

## Common Follow-ups

- How many nodes should the ensemble have and why odd counts?
- What data size should each znode hold?
- How do you rotate configuration safely?

## Red Flags to Avoid

- Using ZooKeeper as a large data store.
- Ignoring session timeout tuning.
- Broadcasting watches from a hot root path.

## 30-second Explanation

"ZooKeeper is a strongly consistent coordination service. I use ephemeral and sequential nodes for membership, election, and locks, and I call out quorum commits, watch semantics, and modern alternatives like etcd/Consul."
