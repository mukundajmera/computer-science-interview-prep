import java.util.Arrays;
import java.util.List;

/**
 * Demo entry point for job-scheduler (v3-optimized).
 */
public class JobSchedulerDemo {
    public static void main(String[] args) {
        JobScheduler scheduler = new JobScheduler();
        ShardManager shards = new ShardManager(8);
        LeaseManager leases = new LeaseManager();
        DeadLetterQueue dlq = new DeadLetterQueue();
        RecoveryManager recovery = new RecoveryManager(leases, dlq, 1);
        IdempotencyStore idem = new IdempotencyStore();

        String owner = shards.ownerFor("job-alpha", Arrays.asList("worker-1", "worker-2"));
        if (idem.tryAcquire("job-alpha:run1", 100L)) {
            if (leases.acquireLease("job-alpha", owner, 100L, 50L)) {
                idem.markCompleted("job-alpha:run1", "ok");
                leases.releaseLease("job-alpha", owner);
            }
        }

        leases.acquireLease("job-beta", "worker-1", 100L, 20L);
        List<String> requeued = recovery.recoverExpired(150L);

        System.out.println("Owner: " + owner);
        System.out.println("Requeued: " + requeued);
        System.out.println(scheduler.describe());
        System.out.println(shards.describe() + " " + leases.describe() + " " + recovery.describe());
    }
}
