import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class CapacityPlannerV3Test {
    private static final String SHARDED = "sharded relational or move to a partitioned NoSQL store";
    private final CapacityPlanner planner = new CapacityPlanner();

    private CapacityPlanner.Plan plan(long reads, long writes, long gb) {
        return planner.planRelational(new CapacityPlanner.Load(reads, writes, gb));
    }

    private static void check(CapacityPlanner.Plan p, long shards, long replicas, String strategy) {
        assertEquals(shards, p.shards);
        assertEquals(replicas, p.readReplicasPerShard);
        assertEquals(strategy, p.strategy);
    }

    @Test
    public void defaults() {
        CapacityPlanner.NodeLimits l = CapacityPlanner.NodeLimits.defaults();
        assertEquals(10000, l.readsPerSec);
        assertEquals(2000, l.writesPerSec);
        assertEquals(2000, l.storageGb);
    }

    @Test
    public void smallLoadFitsOneNode() {
        check(plan(10, 10, 10), 1, 0, "single relational node");
        check(plan(0, 0, 0), 1, 0, "single relational node");
    }

    @Test
    public void readsBoundaryIsUsableReadsNotRawLimit() {
        assertEquals(0, plan(7000, 0, 0).readReplicasPerShard);
        assertEquals(1, plan(7001, 0, 0).readReplicasPerShard);
        assertEquals(1, plan(14000, 0, 0).readReplicasPerShard);
        assertEquals(2, plan(14001, 0, 0).readReplicasPerShard);
        check(plan(7001, 0, 0), 1, 1, "single primary with read replicas");
    }

    @Test
    public void readsAloneNeverForceAShard() {
        check(plan(50000, 500, 300), 1, 7, "single primary with read replicas");
    }

    @Test
    public void writesBoundarySetsShards() {
        assertEquals(1, plan(0, 1400, 0).shards);
        assertEquals(2, plan(0, 1401, 0).shards);
        assertEquals(2, plan(0, 2800, 0).shards);
        assertEquals(3, plan(0, 2801, 0).shards);
        check(plan(1000, 5000, 100), 4, 0, SHARDED);
    }

    @Test
    public void dataBoundarySetsShards() {
        assertEquals(1, plan(0, 0, 1400).shards);
        assertEquals(2, plan(0, 0, 1401).shards);
        assertEquals(3, plan(0, 0, 4200).shards);
    }

    @Test
    public void shardsIsTheLargerOfWritesAndData() {
        assertEquals(3, plan(0, 2801, 1401).shards);
        assertEquals(4, plan(0, 1401, 4201).shards);
    }

    @Test
    public void readsAreSplitAcrossShardsBeforeSizingReplicas() {
        check(plan(20000, 2000, 0), 2, 1, SHARDED);
        assertEquals(1, plan(28000, 2000, 0).readReplicasPerShard);
        assertEquals(2, plan(28002, 2000, 0).readReplicasPerShard);
    }

    @Test
    public void headroomAndCustomLimits() {
        CapacityPlanner.NodeLimits l = new CapacityPlanner.NodeLimits(100, 100, 100);
        check(planner.planRelational(new CapacityPlanner.Load(100, 100, 100), l, 50), 2, 0, SHARDED);
        check(planner.planRelational(new CapacityPlanner.Load(100, 50, 50), l, 100), 1, 0, "single relational node");
        assertEquals(1, planner.planRelational(new CapacityPlanner.Load(0, 29, 0), l, 29).shards);
        assertEquals(2, planner.planRelational(new CapacityPlanner.Load(0, 30, 0), l, 29).shards);
    }

    @Test
    public void validation() {
        CapacityPlanner.NodeLimits d = CapacityPlanner.NodeLimits.defaults();
        CapacityPlanner.Load one = new CapacityPlanner.Load(1, 1, 1);
        Exception e = assertThrows(IllegalArgumentException.class, () -> planner.planRelational(one, d, 0));
        assertEquals("headroom_percent must be in 1..100", e.getMessage());
        e = assertThrows(IllegalArgumentException.class, () -> planner.planRelational(one, d, 101));
        assertEquals("headroom_percent must be in 1..100", e.getMessage());
        for (CapacityPlanner.Load bad : new CapacityPlanner.Load[] {
                new CapacityPlanner.Load(-1, 0, 0), new CapacityPlanner.Load(0, -1, 0), new CapacityPlanner.Load(0, 0, -1)}) {
            e = assertThrows(IllegalArgumentException.class, () -> planner.planRelational(bad));
            assertEquals("load values must not be negative", e.getMessage());
        }
        e = assertThrows(IllegalArgumentException.class,
                () -> planner.planRelational(one, new CapacityPlanner.NodeLimits(1, 1, 1), 50));
        assertEquals("node limits leave no usable capacity", e.getMessage());
    }

    @Test
    public void usableCapacityOfExactlyOneIsAllowed() {
        CapacityPlanner.NodeLimits one = new CapacityPlanner.NodeLimits(1, 1, 1);
        check(planner.planRelational(new CapacityPlanner.Load(3, 1, 1), one, 100), 1, 2, "single primary with read replicas");
        assertEquals(2, planner.planRelational(new CapacityPlanner.Load(1, 2, 1), one, 100).shards);
    }

    @Test
    public void headroomOfOnePercentIsAllowed() {
        CapacityPlanner.NodeLimits l = new CapacityPlanner.NodeLimits(100, 100, 100);
        check(planner.planRelational(new CapacityPlanner.Load(0, 1, 1), l, 1), 1, 0, "single relational node");
        assertEquals(2, planner.planRelational(new CapacityPlanner.Load(0, 2, 0), l, 1).shards);
    }

    @Test
    public void writeAndStorageLimitsAreNotSwapped() {
        CapacityPlanner.NodeLimits l = new CapacityPlanner.NodeLimits(10000, 100, 1000);
        assertEquals(1, planner.planRelational(new CapacityPlanner.Load(0, 0, 500), l, 100).shards);
        assertEquals(5, planner.planRelational(new CapacityPlanner.Load(0, 500, 0), l, 100).shards);
    }

    @Test
    public void anySingleZeroUsableLimitIsRejected() {
        CapacityPlanner.Load one = new CapacityPlanner.Load(1, 1, 1);
        long[][] cases = {{1, 100, 100}, {100, 1, 100}, {100, 100, 1}};
        for (long[] c : cases) {
            Exception e = assertThrows(IllegalArgumentException.class,
                    () -> planner.planRelational(one, new CapacityPlanner.NodeLimits(c[0], c[1], c[2]), 50));
            assertEquals("node limits leave no usable capacity", e.getMessage());
        }
    }
}
