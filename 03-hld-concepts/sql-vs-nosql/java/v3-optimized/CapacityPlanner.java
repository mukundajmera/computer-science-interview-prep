/** Sizes a relational deployment from numbers: replicas for reads, shards for writes and data. */
public class CapacityPlanner {
    public static final class NodeLimits {
        public final long readsPerSec;
        public final long writesPerSec;
        public final long storageGb;

        public NodeLimits(long readsPerSec, long writesPerSec, long storageGb) {
            this.readsPerSec = readsPerSec;
            this.writesPerSec = writesPerSec;
            this.storageGb = storageGb;
        }

        public static NodeLimits defaults() {
            return new NodeLimits(10000, 2000, 2000);
        }
    }

    public static final class Load {
        public final long readsPerSec;
        public final long writesPerSec;
        public final long dataGb;

        public Load(long readsPerSec, long writesPerSec, long dataGb) {
            this.readsPerSec = readsPerSec;
            this.writesPerSec = writesPerSec;
            this.dataGb = dataGb;
        }
    }

    public static final class Plan {
        public final long shards;
        public final long readReplicasPerShard;
        public final String strategy;

        Plan(long shards, long readReplicasPerShard, String strategy) {
            this.shards = shards;
            this.readReplicasPerShard = readReplicasPerShard;
            this.strategy = strategy;
        }
    }

    private static long ceilDiv(long a, long b) {
        return -Math.floorDiv(-a, b);
    }

    public Plan planRelational(Load load, NodeLimits limits, int headroomPercent) {
        if (headroomPercent < 1 || headroomPercent > 100) {
            throw new IllegalArgumentException("headroom_percent must be in 1..100");
        }
        if (load.readsPerSec < 0 || load.writesPerSec < 0 || load.dataGb < 0) {
            throw new IllegalArgumentException("load values must not be negative");
        }
        long usableReads = limits.readsPerSec * headroomPercent / 100;
        long usableWrites = limits.writesPerSec * headroomPercent / 100;
        long usableGb = limits.storageGb * headroomPercent / 100;
        if (Math.min(usableReads, Math.min(usableWrites, usableGb)) < 1) {
            throw new IllegalArgumentException("node limits leave no usable capacity");
        }
        long shards = Math.max(1, Math.max(ceilDiv(load.writesPerSec, usableWrites), ceilDiv(load.dataGb, usableGb)));
        long readsPerShard = ceilDiv(load.readsPerSec, shards);
        long replicas = Math.max(0, ceilDiv(readsPerShard, usableReads) - 1);
        String strategy;
        if (shards > 1) {
            strategy = "sharded relational or move to a partitioned NoSQL store";
        } else if (replicas > 0) {
            strategy = "single primary with read replicas";
        } else {
            strategy = "single relational node";
        }
        return new Plan(shards, replicas, strategy);
    }

    public Plan planRelational(Load load) {
        return planRelational(load, NodeLimits.defaults(), 70);
    }
}
