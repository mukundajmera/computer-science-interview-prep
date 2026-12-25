import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Demo entry point for job-scheduler (v2-extended).
 */
public class JobSchedulerDemo {
    public static void main(String[] args) {
        JobScheduler scheduler = new JobScheduler(2, 100, new ExponentialBackoffPolicy());
        List<String> results = Collections.synchronizedList(new ArrayList<>());

        scheduler.schedule("low-prio", () -> results.add("low"), new OneTimeTrigger(100), 1, null, 0);
        scheduler.schedule("high-prio", () -> results.add("high"), new OneTimeTrigger(100), 10, null, 0);
        scheduler.schedule("heartbeat", () -> results.add("tick"), new FixedIntervalTrigger(100, 50), 5, null, 0);

        scheduler.runDue(100);
        scheduler.runDue(150);
        System.out.println("Executed: " + results);
        System.out.println(scheduler.describe());
        scheduler.stop();
    }
}
