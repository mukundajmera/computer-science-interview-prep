import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class CapacityPlannerTest {

    @Test
    public void testPlanRelationalNormalCase() {
        CapacityPlanner planner = new CapacityPlanner();
        CapacityPlanner.Load load = new CapacityPlanner.Load(5000, 500, 500);
        CapacityPlanner.NodeLimits limits = new CapacityPlanner.NodeLimits(10000, 2000, 2000);
        
        // 70% headroom: usableReads=7000, usableWrites=1400, usableGb=1400
        // shards = max(1, max(500/1400, 500/1400)) = 1
        // readsPerShard = 5000/1 = 5000
        // replicas = max(0, ceil(5000/7000) - 1) = max(0, 1-1) = 0
        CapacityPlanner.Plan plan = planner.planRelational(load, limits, 70);
        
        Assertions.assertEquals(1, plan.shards);
        Assertions.assertEquals(0, plan.readReplicasPerShard);
        Assertions.assertEquals("single relational node", plan.strategy);
    }

    @Test
    public void testPlanRelationalZeroLoadEdgeCase() {
        CapacityPlanner planner = new CapacityPlanner();
        CapacityPlanner.Load load = new CapacityPlanner.Load(0, 0, 0);
        CapacityPlanner.NodeLimits limits = new CapacityPlanner.NodeLimits(1000, 1000, 1000);
        
        CapacityPlanner.Plan plan = planner.planRelational(load, limits, 50);
        
        Assertions.assertEquals(1, plan.shards);
        Assertions.assertEquals(0, plan.readReplicasPerShard);
    }

    @Test
    public void testPlanRelationalInvalidHeadroomThrowsException() {
        CapacityPlanner planner = new CapacityPlanner();
        CapacityPlanner.Load load = new CapacityPlanner.Load(100, 100, 100);
        CapacityPlanner.NodeLimits limits = new CapacityPlanner.NodeLimits(1000, 1000, 1000);
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            planner.planRelational(load, limits, 101);
        });
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            planner.planRelational(load, limits, 0);
        });
    }
}
