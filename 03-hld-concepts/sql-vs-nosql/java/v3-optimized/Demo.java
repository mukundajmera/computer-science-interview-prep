public class Demo {
    public static void main(String[] args) {
        CapacityPlanner planner = new CapacityPlanner();
        CapacityPlanner.Plan p = planner.planRelational(new CapacityPlanner.Load(50000, 500, 300));
        System.out.println(p.shards + " shard(s), " + p.readReplicasPerShard + " replica(s): " + p.strategy);
    }
}
