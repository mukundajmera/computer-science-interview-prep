package v3_optimized;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public class ReadReplicaRouter {
    public static final String ROUND_ROBIN = "round_robin";
    public static final String LEAST_LAG = "least_lag";

    private final String primary;
    private final List<Replica> replicas;
    private final long maxLagMs;
    private final String strategy;
    private final Map<String, Long> userLastWrite;
    private final Map<String, Long> userWriteToken;
    private final AtomicLong tokenCounter = new AtomicLong(0);
    private final AtomicInteger rrIndex = new AtomicInteger(0);
    private long mockTimeMs = -1;

    public static class Replica {
        private final String id;
        private volatile boolean healthy = true;
        private volatile long lagMs = 0;
        private volatile long replayedUpTo = 0; // v3: replication position this replica has applied

        public Replica(String id) {
            this.id = id;
        }

        public String getId() { return id; }
        public boolean isHealthy() { return healthy; }
        public void setHealthy(boolean healthy) { this.healthy = healthy; }
        public long getLagMs() { return lagMs; }
        public void setLagMs(long lagMs) { this.lagMs = lagMs; }
        public long getReplayedUpTo() { return replayedUpTo; }
        public void setReplayedUpTo(long replayedUpTo) { this.replayedUpTo = replayedUpTo; }
    }

    public ReadReplicaRouter(String primary, List<String> replicaIds, long maxLagMs) {
        this(primary, replicaIds, maxLagMs, ROUND_ROBIN);
    }

    public ReadReplicaRouter(String primary, List<String> replicaIds, long maxLagMs, String strategy) {
        if (!ROUND_ROBIN.equals(strategy) && !LEAST_LAG.equals(strategy)) {
            throw new IllegalArgumentException("unknown strategy: " + strategy);
        }
        this.primary = primary;
        this.replicas = new CopyOnWriteArrayList<>();
        for (String id : replicaIds) {
            this.replicas.add(new Replica(id));
        }
        this.maxLagMs = maxLagMs;
        this.strategy = strategy;
        this.userLastWrite = new ConcurrentHashMap<>();
        this.userWriteToken = new ConcurrentHashMap<>();
    }

    protected long now() {
        return mockTimeMs != -1 ? mockTimeMs : System.currentTimeMillis();
    }

    public void setMockTime(long mockTimeMs) {
        this.mockTimeMs = mockTimeMs;
    }

    public String routeWrite(String userId) {
        userLastWrite.put(userId, now());
        userWriteToken.put(userId, tokenCounter.incrementAndGet());
        return primary;
    }

    public long writeToken(String userId) {
        Long token = userWriteToken.get(userId);
        return token == null ? 0 : token;
    }

    public String routeRead(String userId) {
        long now = now();
        Long lastWrite = userLastWrite.get(userId);

        List<Replica> eligible = new ArrayList<>();
        for (Replica r : replicas) {
            if (!r.isHealthy()) {
                continue;
            }
            if (r.getLagMs() > maxLagMs) {
                continue;
            }
            // Read-your-own-writes: if user wrote recently, we need a replica
            // that is fresh enough to have seen the write.
            // We ensure lag is strictly less than elapsed time since write.
            if (lastWrite != null) {
                long elapsed = now - lastWrite;
                if (r.getLagMs() >= elapsed) {
                    continue;
                }
            }
            // v3: token check - the replica must have replayed the user's last write.
            if (r.getReplayedUpTo() < writeToken(userId)) {
                continue;
            }
            eligible.add(r);
        }

        // Fallback to primary if no eligible replicas (or if maxLagMs threshold or RYOW forces it)
        if (eligible.isEmpty()) {
            return primary;
        }

        if (LEAST_LAG.equals(strategy)) {
            // v2: pick the eligible replica with the smallest lag; ties keep list order.
            Replica selected = eligible.get(0);
            for (int i = 1; i < eligible.size(); i++) {
                if (eligible.get(i).getLagMs() < selected.getLagMs()) {
                    selected = eligible.get(i);
                }
            }
            return selected.getId();
        }

        int index = Math.floorMod(rrIndex.getAndIncrement(), eligible.size());
        return eligible.get(index).getId();
    }

    public void updateReplicaHealth(String id, boolean healthy) {
        for (Replica r : replicas) {
            if (r.getId().equals(id)) {
                r.setHealthy(healthy);
                break;
            }
        }
    }

    public void updateReplicaLag(String id, long lagMs) {
        for (Replica r : replicas) {
            if (r.getId().equals(id)) {
                r.setLagMs(lagMs);
                break;
            }
        }
    }

    public void updateReplayPosition(String id, long position) {
        for (Replica r : replicas) {
            if (r.getId().equals(id)) {
                r.setReplayedUpTo(position);
                break;
            }
        }
    }

    public List<Replica> getReplicas() {
        return Collections.unmodifiableList(replicas);
    }
}
