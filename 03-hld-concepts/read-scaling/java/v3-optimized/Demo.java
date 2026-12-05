package v3_optimized;

import java.util.Arrays;

public class Demo {
    public static void main(String[] args) {
        System.out.println("Read Scaling Demo");
        ReadReplicaRouter router = new ReadReplicaRouter("db-primary", Arrays.asList("db-replica-1", "db-replica-2"), 5000);

        System.out.println("Write to primary: " + router.routeWrite("user1"));
        System.out.println("Read without write: " + router.routeRead("user2"));

        router.updateReplicaLag("db-replica-1", 100);
        router.updateReplicaHealth("db-replica-2", false);

        System.out.println("Read eligible replica: " + router.routeRead("user3"));

        // v2: least-lag strategy
        ReadReplicaRouter leastLag = new ReadReplicaRouter("db-primary", Arrays.asList("db-replica-1", "db-replica-2"), 5000, ReadReplicaRouter.LEAST_LAG);
        leastLag.updateReplicaLag("db-replica-1", 300);
        leastLag.updateReplicaLag("db-replica-2", 50);
        System.out.println("Least-lag read: " + leastLag.routeRead("user4"));
        System.out.println("Least-lag read again: " + leastLag.routeRead("user4"));

        // v3: read-your-writes tokens
        ReadReplicaRouter tokens = new ReadReplicaRouter("db-primary", Arrays.asList("db-replica-1", "db-replica-2"), 5000);
        tokens.setMockTime(1000);
        tokens.routeWrite("user5");
        tokens.setMockTime(9000); // past the time-based freshness check
        System.out.println("Write token for user5: " + tokens.writeToken("user5"));
        System.out.println("Read before any replica catches up: " + tokens.routeRead("user5"));
        tokens.updateReplayPosition("db-replica-1", 1);
        System.out.println("Read once db-replica-1 replayed the write: " + tokens.routeRead("user5"));
    }
}
